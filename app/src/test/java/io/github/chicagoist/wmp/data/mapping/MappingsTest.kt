package io.github.chicagoist.wmp.data.mapping

import io.github.chicagoist.wmp.domain.model.Customer
import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.model.Vehicle
import io.github.chicagoist.wmp.domain.model.VehicleId
import java.time.Instant
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MappingsTest {

    private val createdAt = Instant.parse("2026-12-12T09:15:30.123Z")
    private val updatedAt = Instant.parse("2026-12-12T10:00:00Z")

    @Test
    fun `customer survives a round trip through the entity`() {
        val customer = Customer(
            id = CustomerId(UUID.randomUUID()),
            displayName = "Autohaus Nord",
            notes = "Winter storage",
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

        assertEquals(customer, customer.toEntity().toDomain())
    }

    @Test
    fun `customer with no notes survives a round trip`() {
        val customer = Customer(
            id = CustomerId(UUID.randomUUID()),
            displayName = "Autohaus Nord",
            notes = null,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

        assertNull(customer.toEntity().toDomain().notes)
        assertEquals(customer, customer.toEntity().toDomain())
    }

    @Test
    fun `vehicle with a customer survives a round trip`() {
        val vehicle = Vehicle(
            id = VehicleId(UUID.randomUUID()),
            customerId = CustomerId(UUID.randomUUID()),
            description = "VW Golf VII",
            registrationPlate = "B-AB 1234",
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

        assertEquals(vehicle, vehicle.toEntity().toDomain())
    }

    @Test
    fun `vehicle without a customer keeps the association empty`() {
        val vehicle = Vehicle(
            id = VehicleId(UUID.randomUUID()),
            customerId = null,
            description = "Unknown vehicle",
            registrationPlate = null,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

        assertNull(vehicle.toEntity().toDomain().customerId)
        assertEquals(vehicle, vehicle.toEntity().toDomain())
    }

    @Test
    fun `timestamps keep millisecond precision in UTC`() {
        val customer = Customer(
            id = CustomerId(UUID.randomUUID()),
            displayName = "Autohaus Nord",
            notes = null,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

        assertEquals(createdAt.toEpochMilli(), customer.toEntity().createdAtUtc)
        assertEquals(createdAt, customer.toEntity().createdAtUtc.toUtcInstant())
    }
}
