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
import io.github.chicagoist.wmp.domain.validation.VehicleValidator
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
        val vehicle = Vehicle(
            id = VehicleId.random(),
            customerId = normalized.customerId,
            description = normalized.description,
            registrationPlate = normalized.registrationPlate,
            createdAt = now,
            updatedAt = now,
        )
        dao.insert(vehicle.toEntity())
        return VehicleCreation.Created(vehicle)
    }
}
