package io.github.chicagoist.wmp.domain.model

import java.util.UUID

/**
 * Stable identity of a customer record.
 *
 * The pilot uses random UUIDs so records created on separate devices cannot
 * collide when a future synchronization is authorized.
 */
@JvmInline
value class CustomerId(val value: UUID) {
    companion object {
        fun random(): CustomerId = CustomerId(UUID.randomUUID())
    }
}

/** Stable identity of a vehicle record. */
@JvmInline
value class VehicleId(val value: UUID) {
    companion object {
        fun random(): VehicleId = VehicleId(UUID.randomUUID())
    }
}
