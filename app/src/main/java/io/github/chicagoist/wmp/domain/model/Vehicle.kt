package io.github.chicagoist.wmp.domain.model

import io.github.chicagoist.wmp.domain.vin.Vin
import java.time.Instant

/**
 * A vehicle known to the workshop.
 *
 * The association to a customer is optional and historical: it records where a
 * vehicle came from, and a vehicle never owns stored inventory by itself.
 *
 * A vehicle always carries a VIN or a registration plate, so two cars with the
 * same description can be told apart. When the VIN is set, the wheel values
 * the vehicle data screen stores for that model can be shown on the customer's
 * vehicle row; a vehicle known by plate only shows no values, and nothing is
 * guessed.
 */
data class Vehicle(
    val id: VehicleId,
    val customerId: CustomerId?,
    val description: String,
    val registrationPlate: String?,
    val vin: Vin? = null,
    val createdAt: Instant,
    val updatedAt: Instant,
)
