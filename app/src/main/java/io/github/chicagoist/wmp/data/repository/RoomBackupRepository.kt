package io.github.chicagoist.wmp.data.repository

import io.github.chicagoist.wmp.data.local.CustomerDao
import io.github.chicagoist.wmp.data.local.VehicleDao
import io.github.chicagoist.wmp.data.local.VehicleDataDao
import io.github.chicagoist.wmp.data.local.WheelSpecDao
import io.github.chicagoist.wmp.data.mapping.toDomain
import io.github.chicagoist.wmp.data.mapping.toEntity
import io.github.chicagoist.wmp.domain.backup.BackupBundle
import io.github.chicagoist.wmp.domain.backup.BackupMerger
import io.github.chicagoist.wmp.domain.backup.MergeReport
import io.github.chicagoist.wmp.domain.backup.StoredBackupData
import io.github.chicagoist.wmp.domain.repository.BackupRepository
import java.time.Instant

/**
 * Backup against the Room tables.
 *
 * The snapshot and the import both run inside one transaction: a half-written
 * import would break the foreign keys and leave the workshop with rows it did
 * not ask for. The transaction runner is passed in so the repository can be
 * tested with plain JVM fakes instead of an instrumented database.
 */
class RoomBackupRepository(
    private val customerDao: CustomerDao,
    private val vehicleDao: VehicleDao,
    private val vehicleDataDao: VehicleDataDao,
    private val wheelSpecDao: WheelSpecDao,
    private val runInTransaction: suspend (suspend () -> Unit) -> Unit,
) : BackupRepository {

    override suspend fun export(now: Instant): BackupBundle {
        var bundle: BackupBundle? = null
        runInTransaction {
            bundle = BackupBundle(
                writtenAt = now,
                customers = customerDao.findAll().map { it.toDomain() },
                vehicles = vehicleDao.findAll().map { it.toDomain() },
                vinCache = vehicleDataDao.findAll().mapNotNull { it.toDomain() },
                wheelSpecs = wheelSpecDao.findAll().map { it.toDomain() },
            )
        }
        return bundle ?: error("The export transaction returned no snapshot.")
    }

    override suspend fun import(bundle: BackupBundle): MergeReport {
        var report = MergeReport()
        runInTransaction {
            val plan = BackupMerger.plan(stored = stored(), incoming = bundle)

            // Customers first: a vehicle's owner link must point at a row that
            // is already there when the vehicle is written.
            plan.customersToInsert.forEach { customerDao.insert(it.toEntity()) }
            plan.customersToUpdate.forEach { customerDao.update(it.toEntity()) }
            plan.vehiclesToInsert.forEach { vehicleDao.insert(it.toEntity()) }
            plan.vehiclesToUpdate.forEach { vehicleDao.update(it.toEntity()) }
            plan.vinRecordsToUpsert.forEach { vehicleDataDao.upsert(it.toEntity()) }
            plan.wheelValuesToInsert.forEach { wheelSpecDao.insert(it.toEntity()) }

            report = plan.report
        }
        return report
    }

    private suspend fun stored(): StoredBackupData = StoredBackupData(
        customers = customerDao.findAll().map { it.toDomain() },
        vehicles = vehicleDao.findAll().map { it.toDomain() },
        vinCache = vehicleDataDao.findAll().mapNotNull { it.toDomain() },
        wheelSpecs = wheelSpecDao.findAll().map { it.toDomain() },
    )
}
