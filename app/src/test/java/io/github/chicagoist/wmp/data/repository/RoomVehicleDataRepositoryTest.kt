package io.github.chicagoist.wmp.data.repository

import io.github.chicagoist.wmp.data.local.VehicleDataDao
import io.github.chicagoist.wmp.data.local.VehicleDataEntity
import io.github.chicagoist.wmp.data.local.VehicleWheelSpecRow
import io.github.chicagoist.wmp.data.local.VinWmiDao
import io.github.chicagoist.wmp.data.local.VinWmiEntity
import io.github.chicagoist.wmp.data.local.WheelSpecDao
import io.github.chicagoist.wmp.data.local.WheelSpecEntity
import io.github.chicagoist.wmp.data.vin.VinWmiRow
import io.github.chicagoist.wmp.data.vin.VinWmiSeeder
import io.github.chicagoist.wmp.domain.vin.BodyType
import io.github.chicagoist.wmp.domain.vin.DecodedVehicle
import io.github.chicagoist.wmp.domain.vin.FuelType
import io.github.chicagoist.wmp.domain.vin.Vin
import io.github.chicagoist.wmp.domain.vin.VinDecodeAttempt
import io.github.chicagoist.wmp.domain.vin.VinDecoder
import io.github.chicagoist.wmp.domain.vin.VinLookupOutcome
import io.github.chicagoist.wmp.domain.vin.WheelSpecDraft
import io.github.chicagoist.wmp.domain.vin.WheelSpecSaveResult
import io.github.chicagoist.wmp.domain.vin.WheelSpecValidationError
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomVehicleDataRepositoryTest {

    private val now = Instant.parse("2026-12-13T10:00:00Z")

    private val vehicleDataDao = FakeVehicleDataDao()
    private val wheelSpecDao = FakeWheelSpecDao()
    private val vinWmiDao = FakeVinWmiDao()

    private fun repository(decoder: VinDecoder = FakeDecoder(VinDecodeAttempt.Decoded(decodedBmw))) =
        RoomVehicleDataRepository(
            vehicleDataDao = vehicleDataDao,
            wheelSpecDao = wheelSpecDao,
            vinWmiDao = vinWmiDao,
            seeder = seeder,
            decoder = decoder,
        )

    @Test
    fun `an invalid vin never reaches the decoder`() = runBlocking {
        val decoder = FakeDecoder(VinDecodeAttempt.Decoded(decodedBmw))

        val outcome = repository(decoder).lookup("12345", now)

        assertTrue(outcome is VinLookupOutcome.InvalidVin)
        assertEquals(0, decoder.calls)
        assertTrue(vehicleDataDao.rows.isEmpty())
        assertTrue(vinWmiDao.rows.isEmpty())
    }

    @Test
    fun `an online answer is returned and cached`() = runBlocking {
        val outcome = repository().lookup("WBADT43452G296706", now)

        assertTrue(outcome is VinLookupOutcome.Resolved)
        val resolved = outcome as VinLookupOutcome.Resolved
        assertEquals("BMW", resolved.vehicle.make)
        assertEquals("525i", resolved.vehicle.model)
        assertEquals(2002, resolved.vehicle.modelYear)
        assertTrue(resolved.vehicle.decodedOnline)
        assertFalse(resolved.fromCache)
        assertNull(resolved.problem)
        assertNull(resolved.spec)
        assertEquals(1, vehicleDataDao.rows.size)
        // The bundled list was seeded once and used for the extra fields.
        assertEquals(1, vinWmiDao.rows.size)
        assertEquals("BMW M GMBH", resolved.vehicle.wmiManufacturer)
        assertEquals("Germany", resolved.vehicle.wmiCountry)
    }

    @Test
    fun `a cached vin is served without asking again`() = runBlocking {
        val decoder = FakeDecoder(VinDecodeAttempt.Decoded(decodedBmw))
        val repository = repository(decoder)

        repository.lookup("WBADT43452G296706", now)
        val second = repository.lookup("wbadT43452g296706", now)

        assertTrue(second is VinLookupOutcome.Resolved)
        assertTrue((second as VinLookupOutcome.Resolved).fromCache)
        assertEquals(1, decoder.calls)
    }

    @Test
    fun `offline the bundled list still answers and nothing is cached`() = runBlocking {
        val decoder = FakeDecoder(VinDecodeAttempt.Unavailable("No answer from vPIC: offline."))

        val outcome = repository(decoder).lookup("WBADT43452G296706", now)

        assertTrue(outcome is VinLookupOutcome.Resolved)
        val resolved = outcome as VinLookupOutcome.Resolved
        assertEquals("BMW", resolved.vehicle.make)
        assertNull(resolved.vehicle.model)
        assertNull(resolved.vehicle.modelYear)
        assertFalse(resolved.vehicle.decodedOnline)
        assertEquals("No answer from vPIC: offline.", resolved.problem)
        assertTrue(vehicleDataDao.rows.isEmpty())
    }

    @Test
    fun `offline without a local wmi entry the lookup stays unresolved`() = runBlocking {
        val decoder = FakeDecoder(VinDecodeAttempt.Unavailable("No answer from vPIC: offline."))

        val outcome = repository(decoder).lookup("1FTFW1ET5DFC10312", now)

        assertTrue(outcome is VinLookupOutcome.Unresolved)
        val unresolved = outcome as VinLookupOutcome.Unresolved
        assertEquals("1FT", unresolved.vin.wmi)
        assertTrue(unresolved.reason.contains("No local entry for 1FT"))
        assertTrue(vehicleDataDao.rows.isEmpty())
    }

    @Test
    fun `an answer without make model and wmi is unresolved and not cached`() = runBlocking {
        val empty = DecodedVehicle(
            make = null,
            model = null,
            modelYear = null,
            vehicleType = null,
            series = null,
            plantCountry = null,
            hints = listOf("6 - Incomplete VIN."),
        )

        val outcome = repository(FakeDecoder(VinDecodeAttempt.Decoded(empty)))
            .lookup("1FTFW1ET5DFC10312", now)

        assertTrue(outcome is VinLookupOutcome.Unresolved)
        assertEquals("6 - Incomplete VIN.", (outcome as VinLookupOutcome.Unresolved).reason)
        assertTrue(vehicleDataDao.rows.isEmpty())
    }

    @Test
    fun `a saved spec comes back with the next lookup`() = runBlocking {
        val repository = repository()
        repository.lookup("WBADT43452G296706", now)

        val saved = repository.saveWheelSpec(
            WheelSpecDraft(
                make = "BMW",
                model = "525i",
                modelYear = 2002,
                bodyType = BodyType.SALOON,
                fuelType = FuelType.PETROL,
                tyreSize = "225/55 R16 95W",
                boltCount = 5,
                boltTorqueNm = 130,
                pressureFrontKpa = 220,
                pressureRearKpa = 240,
                sourceNote = "BMW owner's manual, page 210, checked by the workshop",
            ),
            now,
        )

        assertTrue(saved is WheelSpecSaveResult.Saved)
        assertEquals(1, wheelSpecDao.rows.size)

        val outcome = repository.lookup("WBADT43452G296706", now)
        val spec = (outcome as VinLookupOutcome.Resolved).spec
        assertEquals("225/55 R16 95W", spec?.tyreSize)
        assertEquals(5, spec?.boltCount)
        assertEquals(BodyType.SALOON, spec?.bodyType)
        assertEquals(FuelType.PETROL, spec?.fuelType)
        assertEquals(130, spec?.boltTorqueNm)
        assertEquals(220, spec?.pressureFrontKpa)
        assertEquals(240, spec?.pressureRearKpa)
        assertEquals(now, spec?.enteredAt)
    }

    @Test
    fun `a tyre size alone is a value and a blank make is rejected`() = runBlocking {
        val repository = repository()

        val tyreOnly = repository.saveWheelSpec(
            WheelSpecDraft(make = "BMW", model = "525i", tyreSize = "225/55 R16", sourceNote = "tyre"),
            now,
        )
        val noMake = repository.saveWheelSpec(
            WheelSpecDraft(make = "  ", model = "525i", boltTorqueNm = 130, sourceNote = "manual"),
            now,
        )

        assertTrue(tyreOnly is WheelSpecSaveResult.Saved)
        assertEquals(
            listOf(WheelSpecValidationError.MakeOrModelRequired),
            (noMake as WheelSpecSaveResult.Rejected).errors,
        )
        assertEquals(1, wheelSpecDao.rows.size)
    }

    @Test
    fun `an empty or unsourced draft is rejected and nothing is written`() = runBlocking {
        val repository = repository()

        val empty = repository.saveWheelSpec(
            WheelSpecDraft(make = "BMW", model = "525i", sourceNote = "manual"),
            now,
        )
        val unsourced = repository.saveWheelSpec(
            WheelSpecDraft(make = "BMW", model = "525i", boltTorqueNm = 130, sourceNote = "  "),
            now,
        )

        assertEquals(
            listOf(WheelSpecValidationError.NoValues),
            (empty as WheelSpecSaveResult.Rejected).errors,
        )
        assertEquals(
            listOf(WheelSpecValidationError.SourceNoteRequired),
            (unsourced as WheelSpecSaveResult.Rejected).errors,
        )
        assertTrue(wheelSpecDao.rows.isEmpty())
    }

    @Test
    fun `the exact model year wins over a generic row and the newest row wins`() =
        runBlocking {
            wheelSpecDao.rows += specRow(year = null, torque = 100, enteredAt = 1_000L)
            wheelSpecDao.rows += specRow(year = 2002, torque = 130, enteredAt = 1_000L)
            wheelSpecDao.rows += specRow(year = 2002, torque = 140, enteredAt = 2_000L)

            val outcome = repository().lookup("WBADT43452G296706", now)

            val spec = (outcome as VinLookupOutcome.Resolved).spec
            assertEquals(140, spec?.boltTorqueNm)
        }

    private fun specRow(year: Int?, torque: Int, enteredAt: Long) = WheelSpecEntity(
        id = java.util.UUID.randomUUID().toString(),
        make = "BMW",
        model = "525i",
        modelYear = year,
        bodyType = null,
        fuelType = null,
        tyreSize = null,
        boltCount = null,
        boltTorqueNm = torque,
        pressureFrontKpa = null,
        pressureRearKpa = null,
        sourceNote = "test",
        sourceUrl = null,
        enteredAtUtc = enteredAt,
    )

    private val seeder = VinWmiSeeder {
        listOf(
            VinWmiRow(
                wmi = "WBA",
                manufacturerName = "BMW M GMBH",
                manufacturerCommonName = "BMW",
                countryName = "Germany",
                vehicleType = "Passenger Car",
            ),
        )
    }

    private class FakeDecoder(private val attempt: VinDecodeAttempt) : VinDecoder {
        var calls = 0
            private set

        override suspend fun decode(vin: Vin): VinDecodeAttempt {
            calls++
            return attempt
        }
    }

    private class FakeVehicleDataDao : VehicleDataDao {
        val rows = mutableMapOf<String, VehicleDataEntity>()

        override suspend fun find(vin: String): VehicleDataEntity? = rows[vin]

        override suspend fun findAll(): List<VehicleDataEntity> = rows.values.toList()

        override suspend fun upsert(entity: VehicleDataEntity) {
            rows[entity.vin] = entity
        }
    }

    private class FakeVinWmiDao : VinWmiDao {
        val rows = mutableListOf<VinWmiEntity>()

        override suspend fun count(): Int = rows.size

        override suspend fun findByWmi(wmi: String): VinWmiEntity? =
            rows.firstOrNull { it.wmi == wmi }

        override suspend fun insertAll(rows: List<VinWmiEntity>) {
            this.rows += rows
        }
    }

    /** Mirrors the SQL of the DAO: exact year first, newest first. */
    private class FakeWheelSpecDao : WheelSpecDao {
        val rows = mutableListOf<WheelSpecEntity>()

        override suspend fun newestFor(
            make: String,
            model: String,
            modelYear: Int?,
        ): WheelSpecEntity? = rows
            .asSequence()
            .filter { it.make.equals(make, ignoreCase = true) && it.model.equals(model, ignoreCase = true) }
            .filter { it.modelYear == null || it.modelYear == modelYear }
            .sortedWith(compareBy({ it.modelYear == null }, { -it.enteredAtUtc }))
            .firstOrNull()

        override suspend fun findAll(): List<WheelSpecEntity> = rows.toList()

        override suspend fun insert(entity: WheelSpecEntity) {
            rows += entity
        }

        /** The join itself needs SQLite, so this fake answers with an empty map. */
        override fun observeForVins(vins: List<String>): Flow<List<VehicleWheelSpecRow>> =
            flowOf(emptyList())
    }

    private companion object {
        val decodedBmw = DecodedVehicle(
            make = "BMW",
            model = "525i",
            modelYear = 2002,
            vehicleType = "PASSENGER CAR",
            series = "5-Series",
            plantCountry = "GERMANY",
        )
    }
}
