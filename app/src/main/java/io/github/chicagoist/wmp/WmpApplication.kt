package io.github.chicagoist.wmp

import android.app.Application
import android.content.Context
import androidx.room.withTransaction
import io.github.chicagoist.wmp.data.backup.BackupFileStore
import io.github.chicagoist.wmp.data.local.WmpDatabase
import io.github.chicagoist.wmp.data.remote.VpicClient
import io.github.chicagoist.wmp.data.repository.RoomBackupRepository
import io.github.chicagoist.wmp.data.repository.RoomCustomerRepository
import io.github.chicagoist.wmp.data.repository.RoomVehicleDataRepository
import io.github.chicagoist.wmp.data.repository.RoomVehicleRepository
import io.github.chicagoist.wmp.data.vin.AssetVinCutSource
import io.github.chicagoist.wmp.domain.repository.BackupRepository
import io.github.chicagoist.wmp.domain.repository.CustomerRepository
import io.github.chicagoist.wmp.domain.repository.VehicleDataRepository
import io.github.chicagoist.wmp.domain.repository.VehicleRepository
import io.github.chicagoist.wmp.domain.vin.VinDecoder

/**
 * Composition root.
 *
 * The pilot wires its objects by hand instead of pulling in a DI framework:
 * two screens and three repositories do not yet justify one. The container is
 * created lazily, so the database is opened when something actually reads.
 */
class WmpApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    private val database by lazy { WmpDatabase.build(appContext) }

    private val vinDecoder: VinDecoder by lazy { VpicClient() }

    val customerRepository: CustomerRepository by lazy {
        RoomCustomerRepository(database.customerDao())
    }

    val vehicleRepository: VehicleRepository by lazy {
        RoomVehicleRepository(database.vehicleDao())
    }

    /**
     * The owner authorized network access to NHTSA vPIC only; no other remote
     * service is wired anywhere in the application.
     */
    val vehicleDataRepository: VehicleDataRepository by lazy {
        RoomVehicleDataRepository(
            vehicleDataDao = database.vehicleDataDao(),
            wheelSpecDao = database.wheelSpecDao(),
            vinWmiDao = database.vinWmiDao(),
            seeder = AssetVinCutSource(appContext.assets),
            decoder = vinDecoder,
        )
    }

    /** Export and import of the whole local data set. */
    val backupRepository: BackupRepository by lazy {
        RoomBackupRepository(
            customerDao = database.customerDao(),
            vehicleDao = database.vehicleDao(),
            vehicleDataDao = database.vehicleDataDao(),
            wheelSpecDao = database.wheelSpecDao(),
            runInTransaction = { block -> database.withTransaction { block() } },
        )
    }

    /** Reads and writes the file the user picks, through the system picker. */
    val backupFileStore: BackupFileStore by lazy { BackupFileStore(appContext) }
}
