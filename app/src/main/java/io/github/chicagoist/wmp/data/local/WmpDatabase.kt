package io.github.chicagoist.wmp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * The Room schema this build writes. A backup file records the same number, so
 * a file from a newer app is refused instead of being read with missing fields.
 */
const val WMP_SCHEMA_VERSION = 4

/**
 * The pilot database.
 *
 * Schema 1 was the Phase 1 customer/vehicle schema. Schema 2 adds the vehicle
 * data tables: the bundled WMI list, the vPIC cache and the wheel
 * specifications. Schema 3 adds the optional VIN of a vehicle, so the stored
 * wheel values can be shown on the customer's vehicle row. Schema 4 adds the
 * tyre size, the bolt count, the body type and the fuel type to a wheel
 * record. Schemas are exported to `app/schemas` so every migration is reviewed
 * as a diff.
 *
 * There is deliberately no `fallbackToDestructiveMigration()`: losing a
 * workshop's data because a schema changed is not an acceptable failure mode.
 */
@Database(
    entities = [
        CustomerEntity::class,
        VehicleEntity::class,
        VinWmiEntity::class,
        VehicleDataEntity::class,
        WheelSpecEntity::class,
    ],
    version = WMP_SCHEMA_VERSION,
    exportSchema = true,
)
abstract class WmpDatabase : RoomDatabase() {

    abstract fun customerDao(): CustomerDao

    abstract fun vehicleDao(): VehicleDao

    abstract fun vinWmiDao(): VinWmiDao

    abstract fun vehicleDataDao(): VehicleDataDao

    abstract fun wheelSpecDao(): WheelSpecDao

    companion object {
        const val NAME = "wmp.db"

        fun build(context: Context): WmpDatabase = Room
            .databaseBuilder(context.applicationContext, WmpDatabase::class.java, NAME)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
            .build()
    }
}
