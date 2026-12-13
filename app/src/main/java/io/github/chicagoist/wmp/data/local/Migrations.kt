package io.github.chicagoist.wmp.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Schema 3 → 4: tyre size, bolt count, body type and fuel type of a wheel
 * record.
 *
 * Four nullable columns, so every existing row stays valid and nothing is
 * filled in: a row entered before this schema keeps no tyre size and no body
 * type instead of a guessed one.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `wheel_specs` ADD COLUMN `bodyType` TEXT")
        db.execSQL("ALTER TABLE `wheel_specs` ADD COLUMN `fuelType` TEXT")
        db.execSQL("ALTER TABLE `wheel_specs` ADD COLUMN `tyreSize` TEXT")
        db.execSQL("ALTER TABLE `wheel_specs` ADD COLUMN `boltCount` INTEGER")
    }
}

/**
 * Schema 2 → 3: the optional VIN of a vehicle.
 *
 * A nullable column, so every existing row stays valid and nothing is filled
 * in: a vehicle whose VIN the workshop never wrote down keeps no VIN.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `vin` TEXT")
    }
}

/**
 * Schema 1 → 2: the vehicle data tables.
 *
 * The SQL matches exactly what Room generates for the entities, because Room
 * validates the migrated schema at open time. If it did not match, the app
 * would crash on the first launch after the update rather than lose data —
 * which is the intended failure mode.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `vin_wmi` (" +
                "`wmi` TEXT NOT NULL, " +
                "`manufacturerName` TEXT NOT NULL, " +
                "`manufacturerCommonName` TEXT, " +
                "`countryName` TEXT, " +
                "`vehicleType` TEXT, " +
                "PRIMARY KEY(`wmi`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `vehicle_vin_cache` (" +
                "`vin` TEXT NOT NULL, " +
                "`wmi` TEXT, " +
                "`make` TEXT, " +
                "`model` TEXT, " +
                "`modelYear` INTEGER, " +
                "`vehicleType` TEXT, " +
                "`series` TEXT, " +
                "`plantCountry` TEXT, " +
                "`wmiManufacturer` TEXT, " +
                "`wmiCountry` TEXT, " +
                "`decodedAtUtc` INTEGER NOT NULL, " +
                "PRIMARY KEY(`vin`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `wheel_specs` (" +
                "`id` TEXT NOT NULL, " +
                "`make` TEXT NOT NULL, " +
                "`model` TEXT NOT NULL, " +
                "`modelYear` INTEGER, " +
                "`boltTorqueNm` INTEGER, " +
                "`pressureFrontKpa` INTEGER, " +
                "`pressureRearKpa` INTEGER, " +
                "`sourceNote` TEXT NOT NULL, " +
                "`sourceUrl` TEXT, " +
                "`enteredAtUtc` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_wheel_specs_make_model` " +
                "ON `wheel_specs` (`make`, `model`)",
        )
    }
}
