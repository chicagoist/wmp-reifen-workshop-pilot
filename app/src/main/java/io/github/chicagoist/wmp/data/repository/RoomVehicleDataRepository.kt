package io.github.chicagoist.wmp.data.repository

import io.github.chicagoist.wmp.data.local.VehicleDataDao
import io.github.chicagoist.wmp.data.local.VinWmiDao
import io.github.chicagoist.wmp.data.local.WheelSpecDao
import io.github.chicagoist.wmp.data.mapping.toDomain
import io.github.chicagoist.wmp.data.mapping.toEntity
import io.github.chicagoist.wmp.data.vin.VinWmiSeeder
import io.github.chicagoist.wmp.domain.repository.VehicleDataRepository
import io.github.chicagoist.wmp.domain.vin.VehicleData
import io.github.chicagoist.wmp.domain.vin.Vin
import io.github.chicagoist.wmp.domain.vin.VinDecodeAttempt
import io.github.chicagoist.wmp.domain.vin.VinDecoder
import io.github.chicagoist.wmp.domain.vin.VinLookupOutcome
import io.github.chicagoist.wmp.domain.vin.VinParseResult
import io.github.chicagoist.wmp.domain.vin.WheelSpec
import io.github.chicagoist.wmp.domain.vin.WheelSpecDraft
import io.github.chicagoist.wmp.domain.vin.WheelSpecId
import io.github.chicagoist.wmp.domain.vin.WheelSpecSaveResult
import io.github.chicagoist.wmp.domain.vin.WheelSpecValidator
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Cache-first VIN lookup.
 *
 * 1. A cached vPIC answer is served without a network call.
 * 2. Otherwise the bundled WMI list and vPIC are asked, and the vPIC answer is
 *    cached.
 * 3. When vPIC cannot be reached, the bundled list still answers with the
 *    manufacturer and the plant country, marked as incomplete.
 *
 * Only vPIC answers are cached. A record built from the bundled list alone is
 * never written, so the next lookup asks vPIC again instead of hiding a
 * network problem forever.
 */
class RoomVehicleDataRepository(
    private val vehicleDataDao: VehicleDataDao,
    private val wheelSpecDao: WheelSpecDao,
    private val vinWmiDao: VinWmiDao,
    private val seeder: VinWmiSeeder,
    private val decoder: VinDecoder,
) : VehicleDataRepository {

    private val seedMutex = Mutex()

    @Volatile
    private var seeded = false

    override suspend fun lookup(rawVin: String, now: Instant): VinLookupOutcome {
        val vin = when (val parsed = Vin.parse(rawVin)) {
            is VinParseResult.Invalid -> return VinLookupOutcome.InvalidVin(parsed.errors)
            is VinParseResult.Valid -> parsed.vin
        }

        val cached = vehicleDataDao.find(vin.value)?.toDomain()
        if (cached != null) {
            return VinLookupOutcome.Resolved(
                vehicle = cached,
                spec = specFor(cached),
                fromCache = true,
            )
        }

        ensureSeeded()
        val wmiRow = vinWmiDao.findByWmi(vin.wmi)

        return when (val attempt = decoder.decode(vin)) {
            is VinDecodeAttempt.Decoded -> {
                val decoded = attempt.vehicle
                val make = decoded.make
                    ?: wmiRow?.manufacturerCommonName
                    ?: wmiRow?.manufacturerName

                if (make == null && decoded.model == null) {
                    return VinLookupOutcome.Unresolved(
                        vin = vin,
                        reason = decoded.hints.firstOrNull()
                            ?: "vPIC returned no values for this VIN.",
                    )
                }

                val vehicle = VehicleData(
                    vin = vin,
                    make = make,
                    model = decoded.model,
                    modelYear = decoded.modelYear,
                    vehicleType = decoded.vehicleType ?: wmiRow?.vehicleType,
                    series = decoded.series,
                    plantCountry = decoded.plantCountry ?: wmiRow?.countryName,
                    wmiManufacturer = wmiRow?.manufacturerName,
                    wmiCountry = wmiRow?.countryName,
                    decodedOnline = true,
                    decodedAt = now,
                    hints = decoded.hints,
                )
                vehicleDataDao.upsert(vehicle.toEntity())
                VinLookupOutcome.Resolved(
                    vehicle = vehicle,
                    spec = specFor(vehicle),
                    fromCache = false,
                )
            }

            is VinDecodeAttempt.Unavailable -> {
                if (wmiRow == null) {
                    VinLookupOutcome.Unresolved(
                        vin = vin,
                        reason = "${attempt.reason} No local entry for ${vin.wmi} exists.",
                    )
                } else {
                    VinLookupOutcome.Resolved(
                        vehicle = VehicleData(
                            vin = vin,
                            make = wmiRow.manufacturerCommonName ?: wmiRow.manufacturerName,
                            model = null,
                            modelYear = null,
                            vehicleType = wmiRow.vehicleType,
                            series = null,
                            plantCountry = wmiRow.countryName,
                            wmiManufacturer = wmiRow.manufacturerName,
                            wmiCountry = wmiRow.countryName,
                            decodedOnline = false,
                            decodedAt = now,
                        ),
                        spec = null,
                        fromCache = false,
                        problem = attempt.reason,
                    )
                }
            }
        }
    }

    override suspend fun saveWheelSpec(draft: WheelSpecDraft, now: Instant): WheelSpecSaveResult {
        val errors = WheelSpecValidator.validate(draft)
        if (errors.isNotEmpty()) {
            return WheelSpecSaveResult.Rejected(errors)
        }

        val normalized = WheelSpecValidator.normalize(draft)
        val spec = WheelSpec(
            id = WheelSpecId.random(),
            make = normalized.make,
            model = normalized.model,
            modelYear = normalized.modelYear,
            bodyType = normalized.bodyType,
            fuelType = normalized.fuelType,
            tyreSize = normalized.tyreSize,
            boltCount = normalized.boltCount,
            boltTorqueNm = normalized.boltTorqueNm,
            pressureFrontKpa = normalized.pressureFrontKpa,
            pressureRearKpa = normalized.pressureRearKpa,
            sourceNote = normalized.sourceNote,
            sourceUrl = normalized.sourceUrl,
            enteredAt = now,
        )
        wheelSpecDao.insert(spec.toEntity())
        return WheelSpecSaveResult.Saved(spec)
    }

    override fun observeWheelSpecs(vins: List<String>): Flow<Map<String, WheelSpec>> {
        if (vins.isEmpty()) return flowOf(emptyMap())
        return wheelSpecDao.observeForVins(vins).map { rows ->
            // The query returns the newest row first for each VIN, so the first
            // row of a group is the value that applies.
            rows.groupBy { row -> row.vin }
                .mapValues { (_, grouped) -> grouped.first().toDomain() }
        }
    }

    private suspend fun specFor(vehicle: VehicleData): WheelSpec? {
        val (make, model) = vehicle.makeAndModel ?: return null
        return wheelSpecDao.newestFor(make, model, vehicle.modelYear)?.toDomain()
    }

    private suspend fun ensureSeeded() {
        if (seeded) return
        seedMutex.withLock {
            if (seeded) return
            if (vinWmiDao.count() == 0) {
                vinWmiDao.insertAll(seeder.rows().map { it.toEntity() })
            }
            seeded = true
        }
    }
}
