package io.github.chicagoist.wmp.domain.model

import java.time.Instant

/**
 * A vehicle known to the workshop.
 *
 * The association to a customer is optional and historical: it records where a
 * vehicle came from, and a vehicle never owns stored inventory by itself.
 */
data class Vehicle(
    val id: VehicleId,
    val customerId: CustomerId?,
    val description: String,
    val registrationPlate: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)
