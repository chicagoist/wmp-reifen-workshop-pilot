package io.github.chicagoist.wmp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * The pilot database.
 *
 * Schema version 1 is the initial Phase 1 schema. Schemas are exported to
 * `app/schemas` so the first migration can be reviewed as a diff.
 *
 * There is deliberately no `fallbackToDestructiveMigration()`: losing a
 * workshop's data because a schema changed is not an acceptable failure mode.
 */
@Database(
    entities = [CustomerEntity::class, VehicleEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class WmpDatabase : RoomDatabase() {

    abstract fun customerDao(): CustomerDao

    abstract fun vehicleDao(): VehicleDao

    companion object {
        const val NAME = "wmp.db"

        fun build(context: Context): WmpDatabase = Room
            .databaseBuilder(context.applicationContext, WmpDatabase::class.java, NAME)
            .build()
    }
}
