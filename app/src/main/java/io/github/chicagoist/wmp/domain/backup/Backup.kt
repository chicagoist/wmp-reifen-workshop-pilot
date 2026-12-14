package io.github.chicagoist.wmp.domain.backup

import io.github.chicagoist.wmp.domain.model.Customer
import io.github.chicagoist.wmp.domain.model.Vehicle
import io.github.chicagoist.wmp.domain.vin.VehicleData
import io.github.chicagoist.wmp.domain.vin.WheelSpec
import java.time.Instant

/**
 * A file that holds the workshop data of one installation.
 *
 * The bundle is a snapshot, not a database copy: a database file cannot be
 * merged with another one, and opening a foreign SQLite file would bypass every
 * Room rule. The snapshot is read inside one transaction, so it is consistent.
 */
data class BackupBundle(
    val writtenAt: Instant,
    val customers: List<Customer>,
    val vehicles: List<Vehicle>,
    val vinCache: List<VehicleData>,
    val wheelSpecs: List<WheelSpec>,
)

/** Everything the local installation already holds, in domain form. */
data class StoredBackupData(
    val customers: List<Customer>,
    val vehicles: List<Vehicle>,
    val vinCache: List<VehicleData>,
    val wheelSpecs: List<WheelSpec>,
)

/**
 * What one merge added, changed and left alone.
 *
 * [skipped] counts the records that were already present and not newer, so a
 * report of zero changes is visible instead of pretending that nothing was in
 * the file.
 */
data class MergeReport(
    val customersAdded: Int = 0,
    val customersUpdated: Int = 0,
    val vehiclesAdded: Int = 0,
    val vehiclesUpdated: Int = 0,
    val vinRecordsAdded: Int = 0,
    val vinRecordsUpdated: Int = 0,
    val wheelValuesAdded: Int = 0,
    val skipped: Int = 0,
) {
    val hasChanges: Boolean
        get() = customersAdded + customersUpdated + vehiclesAdded + vehiclesUpdated +
            vinRecordsAdded + vinRecordsUpdated + wheelValuesAdded > 0
}

/** The rows to write and the report to show. Nothing here deletes data. */
data class MergePlan(
    val customersToInsert: List<Customer>,
    val customersToUpdate: List<Customer>,
    val vehiclesToInsert: List<Vehicle>,
    val vehiclesToUpdate: List<Vehicle>,
    val vinRecordsToUpsert: List<VehicleData>,
    val wheelValuesToInsert: List<WheelSpec>,
    val report: MergeReport,
)

/** A readable refusal for an import attempt. */
class BackupFormatException(message: String) : Exception(message)

/**
 * The merge rules of the pilot.
 *
 * - Nothing is deleted. An import only adds rows or replaces a row with a newer
 *   version of the same record.
 * - A customer is the same customer when the identifier is the same. A newer
 *   `updatedAt` wins; the creation time of the stored row is kept.
 * - A vehicle is the same vehicle when the identifier is the same, or when the
 *   VIN is the same. The VIN match is what stops two phones from storing the
 *   same car twice. The identifier of the stored row is kept, because it may
 *   already be referenced by stored data.
 * - A vehicle whose owner is not in the stored data and not in the file loses
 *   the owner link instead of pointing at a missing customer.
 * - A VIN cache row is keyed by the VIN; a newer decode wins.
 * - A wheel value is append-only. The same identifier is the same row and is
 *   never overwritten; a newer value is a new row with a new identifier.
 */
object BackupMerger {

    fun plan(stored: StoredBackupData, incoming: BackupBundle): MergePlan {
        val knownCustomerIds = buildSet {
            stored.customers.forEach { add(it.id) }
            incoming.customers.forEach { add(it.id) }
        }

        val storedCustomers = stored.customers.associateBy { it.id }
        val customersToInsert = mutableListOf<Customer>()
        val customersToUpdate = mutableListOf<Customer>()
        var skipped = 0

        incoming.customers.forEach { candidate ->
            val current = storedCustomers[candidate.id]
            when {
                current == null -> customersToInsert += candidate
                candidate.updatedAt > current.updatedAt -> customersToUpdate += candidate.copy(
                    createdAt = current.createdAt,
                )
                else -> skipped++
            }
        }

        val storedVehiclesById = stored.vehicles.associateBy { it.id }
        val storedVehiclesByVin = stored.vehicles
            .mapNotNull { vehicle -> vehicle.vin?.let { vin -> vin.value to vehicle } }
            .toMap()
        val vehiclesToInsert = mutableListOf<Vehicle>()
        val vehiclesToUpdate = mutableListOf<Vehicle>()

        incoming.vehicles.forEach { candidate ->
            val current = storedVehiclesById[candidate.id]
                ?: candidate.vin?.let { vin -> storedVehiclesByVin[vin.value] }
            val resolved = candidate.withKnownOwner(knownCustomerIds)
            when {
                current == null -> vehiclesToInsert += resolved
                resolved.updatedAt > current.updatedAt -> vehiclesToUpdate += resolved.copy(
                    id = current.id,
                    createdAt = earlierOf(current.createdAt, resolved.createdAt),
                )
                else -> skipped++
            }
        }

        val storedVinCache = stored.vinCache.associateBy { it.vin.value }
        val vinRecordsToUpsert = mutableListOf<VehicleData>()

        incoming.vinCache.forEach { candidate ->
            val current = storedVinCache[candidate.vin.value]
            when {
                current == null -> vinRecordsToUpsert += candidate
                candidate.decodedAt > current.decodedAt -> vinRecordsToUpsert += candidate
                else -> skipped++
            }
        }

        val storedSpecIds = stored.wheelSpecs.mapTo(mutableSetOf()) { it.id }
        val wheelValuesToInsert = mutableListOf<WheelSpec>()

        incoming.wheelSpecs.forEach { candidate ->
            if (storedSpecIds.add(candidate.id)) {
                wheelValuesToInsert += candidate
            } else {
                skipped++
            }
        }

        return MergePlan(
            customersToInsert = customersToInsert,
            customersToUpdate = customersToUpdate,
            vehiclesToInsert = vehiclesToInsert,
            vehiclesToUpdate = vehiclesToUpdate,
            vinRecordsToUpsert = vinRecordsToUpsert,
            wheelValuesToInsert = wheelValuesToInsert,
            report = MergeReport(
                customersAdded = customersToInsert.size,
                customersUpdated = customersToUpdate.size,
                vehiclesAdded = vehiclesToInsert.size,
                vehiclesUpdated = vehiclesToUpdate.size,
                vinRecordsAdded = incoming.vinCache.count { it.vin.value !in storedVinCache },
                vinRecordsUpdated = vinRecordsToUpsert.count { it.vin.value in storedVinCache },
                wheelValuesAdded = wheelValuesToInsert.size,
                skipped = skipped,
            ),
        )
    }

    private fun Vehicle.withKnownOwner(knownIds: Set<io.github.chicagoist.wmp.domain.model.CustomerId>) =
        if (customerId != null && customerId !in knownIds) copy(customerId = null) else this

    private fun earlierOf(first: Instant, second: Instant): Instant =
        if (first <= second) first else second
}
