package io.github.chicagoist.wmp.data.repository

import io.github.chicagoist.wmp.data.local.VehicleDao
import io.github.chicagoist.wmp.data.mapping.toDomain
import io.github.chicagoist.wmp.data.mapping.toEntity
import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.model.Vehicle
import io.github.chicagoist.wmp.domain.model.VehicleId
import io.github.chicagoist.wmp.domain.repository.VehicleRepository
import io.github.chicagoist.wmp.domain.validation.VehicleCreation
import io.github.chicagoist.wmp.domain.validation.VehicleDraft
import io.github.chicagoist.wmp.domain.validation.VehicleUpdate
import io.github.chicagoist.wmp.domain.validation.VehicleValidationError
import io.github.chicagoist.wmp.domain.validation.VehicleValidator
import io.github.chicagoist.wmp.domain.vin.Vin
import io.github.chicagoist.wmp.domain.vin.VinParseResult
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Room-backed vehicle repository. The customer link stays optional. */
class RoomVehicleRepository(
    private val dao: VehicleDao,
) : VehicleRepository {

    override fun observeVehiclesOf(customerId: CustomerId): Flow<List<Vehicle>> =
        dao.observeForCustomer(customerId.value.toString())
            .map { entities -> entities.map { it.toDomain() } }

    override suspend fun vehicleById(id: VehicleId): Vehicle? =
        dao.findById(id.value.toString())?.toDomain()

    override suspend fun create(draft: VehicleDraft, now: Instant): VehicleCreation {
        val errors = VehicleValidator.validate(draft)
        if (errors.isNotEmpty()) {
            return VehicleCreation.Rejected(errors)
        }

        val normalized = VehicleValidator.normalize(draft)
        val vin = when (val parsed = normalized.vin?.let { Vin.parse(it) }) {
            null -> null
            is VinParseResult.Valid -> parsed.vin
            // The validator already accepted the VIN, so a rejected parse here
            // would mean the two rules drifted apart. Report it, never store a
            // null in place of a number the user typed.
            is VinParseResult.Invalid -> return VehicleCreation.Rejected(
                listOf(VehicleValidationError.InvalidVin(parsed.errors)),
            )
        }
        val vehicle = Vehicle(
            id = VehicleId.random(),
            customerId = normalized.customerId,
            description = normalized.description,
            registrationPlate = normalized.registrationPlate,
            vin = vin,
            createdAt = now,
            updatedAt = now,
        )
        dao.insert(vehicle.toEntity())
        return VehicleCreation.Created(vehicle)
    }

    override suspend fun update(
        id: VehicleId,
        draft: VehicleDraft,
        now: Instant,
    ): VehicleUpdate {
        val errors = VehicleValidator.validate(draft)
        if (errors.isNotEmpty()) {
            return VehicleUpdate.Rejected(errors)
        }

        val stored = dao.findById(id.value.toString())?.toDomain()
            ?: return VehicleUpdate.NotFound
        val normalized = VehicleValidator.normalize(draft)
        val vin = when (val parsed = normalized.vin?.let { Vin.parse(it) }) {
            null -> null
            is VinParseResult.Valid -> parsed.vin
            is VinParseResult.Invalid -> return VehicleUpdate.Rejected(
                listOf(VehicleValidationError.InvalidVin(parsed.errors)),
            )
        }
        val vehicle = stored.copy(
            description = normalized.description,
            registrationPlate = normalized.registrationPlate,
            vin = vin,
            updatedAt = now,
        )
        dao.update(vehicle.toEntity())
        return VehicleUpdate.Updated(vehicle)
    }

    override suspend fun delete(id: VehicleId): Boolean =
        dao.deleteById(id.value.toString()) > 0
}
