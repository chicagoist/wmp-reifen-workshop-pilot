package io.github.chicagoist.wmp.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room representation of a customer. Identifiers are stored as the canonical
 * UUID string, timestamps as UTC epoch milliseconds; conversion happens in the
 * mapping layer so the domain never sees storage types.
 */
@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val notes: String?,
    val createdAtUtc: Long,
    val updatedAtUtc: Long,
)

/**
 * Room representation of a vehicle.
 *
 * The customer link is nullable and uses `ON DELETE SET NULL`: removing a
 * customer must not erase the vehicles that once came from them, because the
 * association is historical provenance rather than ownership.
 */
@Entity(
    tableName = "vehicles",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("customerId")],
)
data class VehicleEntity(
    @PrimaryKey val id: String,
    val customerId: String?,
    val description: String,
    val registrationPlate: String?,
    /** Nullable since schema 3: a vehicle may be known by plate only. */
    val vin: String?,
    val createdAtUtc: Long,
    val updatedAtUtc: Long,
)
