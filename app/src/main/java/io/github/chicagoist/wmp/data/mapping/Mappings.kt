package io.github.chicagoist.wmp.data.mapping

import io.github.chicagoist.wmp.data.local.CustomerEntity
import io.github.chicagoist.wmp.data.local.VehicleEntity
import io.github.chicagoist.wmp.domain.model.Customer
import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.model.Vehicle
import io.github.chicagoist.wmp.domain.model.VehicleId
import java.time.Instant
import java.util.UUID

/**
 * Pure entity/domain conversions. They run on the JVM without Android, which is
 * why the round-trip is unit-tested rather than left to an instrumented test.
 */
internal fun Instant.toUtcEpochMilli(): Long = toEpochMilli()

internal fun Long.toUtcInstant(): Instant = Instant.ofEpochMilli(this)

fun CustomerEntity.toDomain(): Customer = Customer(
    id = CustomerId(UUID.fromString(id)),
    displayName = displayName,
    notes = notes,
    createdAt = createdAtUtc.toUtcInstant(),
    updatedAt = updatedAtUtc.toUtcInstant(),
)

fun Customer.toEntity(): CustomerEntity = CustomerEntity(
    id = id.value.toString(),
    displayName = displayName,
    notes = notes,
    createdAtUtc = createdAt.toUtcEpochMilli(),
    updatedAtUtc = updatedAt.toUtcEpochMilli(),
)

fun VehicleEntity.toDomain(): Vehicle = Vehicle(
    id = VehicleId(UUID.fromString(id)),
    customerId = customerId?.let { CustomerId(UUID.fromString(it)) },
    description = description,
    registrationPlate = registrationPlate,
    createdAt = createdAtUtc.toUtcInstant(),
    updatedAt = updatedAtUtc.toUtcInstant(),
)

fun Vehicle.toEntity(): VehicleEntity = VehicleEntity(
    id = id.value.toString(),
    customerId = customerId?.value?.toString(),
    description = description,
    registrationPlate = registrationPlate,
    createdAtUtc = createdAt.toUtcEpochMilli(),
    updatedAtUtc = updatedAt.toUtcEpochMilli(),
)
