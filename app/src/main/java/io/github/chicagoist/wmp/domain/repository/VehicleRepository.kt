package io.github.chicagoist.wmp.domain.repository

import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.model.Vehicle
import io.github.chicagoist.wmp.domain.model.VehicleId
import io.github.chicagoist.wmp.domain.validation.VehicleCreation
import io.github.chicagoist.wmp.domain.validation.VehicleDraft
import io.github.chicagoist.wmp.domain.validation.VehicleUpdate
import java.time.Instant
import kotlinx.coroutines.flow.Flow

/** Domain-owned contract for vehicle persistence. A vehicle may exist without a customer. */
interface VehicleRepository {
    fun observeVehiclesOf(customerId: CustomerId): Flow<List<Vehicle>>

    suspend fun vehicleById(id: VehicleId): Vehicle?

    suspend fun create(draft: VehicleDraft, now: Instant): VehicleCreation

    /**
     * Changes the description, plate and VIN of a stored vehicle. The customer
     * link and the creation time are kept, so provenance is not rewritten by
     * an edit.
     */
    suspend fun update(id: VehicleId, draft: VehicleDraft, now: Instant): VehicleUpdate

    /** Removes a vehicle. The wheel values stored by VIN stay in the app. */
    suspend fun delete(id: VehicleId): Boolean
}
