package io.github.chicagoist.wmp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VinWmiDao {

    @Query("SELECT COUNT(*) FROM vin_wmi")
    suspend fun count(): Int

    @Query("SELECT * FROM vin_wmi WHERE wmi = :wmi")
    suspend fun findByWmi(wmi: String): VinWmiEntity?

    /** IGNORE, not REPLACE: seeding twice must not overwrite a row. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(rows: List<VinWmiEntity>)
}

@Dao
interface VehicleDataDao {

    @Query("SELECT * FROM vehicle_vin_cache WHERE vin = :vin")
    suspend fun find(vin: String): VehicleDataEntity?

    /** Every cached decode, for a backup snapshot. */
    @Query("SELECT * FROM vehicle_vin_cache")
    suspend fun findAll(): List<VehicleDataEntity>

    /** The cache holds derived data: a newer answer replaces the older one. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VehicleDataEntity)
}

@Dao
interface WheelSpecDao {

    /**
     * The newest row for this vehicle. A row without a model year applies to
     * every year of that model; a row with the exact year wins over it.
     */
    @Query(
        "SELECT * FROM wheel_specs WHERE make = :make COLLATE NOCASE AND model = :model COLLATE NOCASE " +
            "AND (modelYear IS NULL OR modelYear = :modelYear) " +
            "ORDER BY modelYear IS NULL ASC, enteredAtUtc DESC LIMIT 1",
    )
    suspend fun newestFor(make: String, model: String, modelYear: Int?): WheelSpecEntity?

    /**
     * The stored values of several VINs at once, for the customer screen.
     *
     * The key of a value is the make and the model of the decoded vehicle, so
     * the join runs through the VIN cache. Rows come newest first per VIN and
     * the exact model year first, so the caller takes the first row of each VIN.
     */
    @Query(
        "SELECT cached.vin AS vin, spec.* FROM wheel_specs AS spec " +
            "INNER JOIN vehicle_vin_cache AS cached " +
            "ON cached.make = spec.make COLLATE NOCASE AND cached.model = spec.model COLLATE NOCASE " +
            "WHERE cached.vin IN (:vins) " +
            "AND (spec.modelYear IS NULL OR spec.modelYear = cached.modelYear) " +
            "ORDER BY cached.vin, spec.modelYear IS NULL ASC, spec.enteredAtUtc DESC",
    )
    fun observeForVins(vins: List<String>): Flow<List<VehicleWheelSpecRow>>

    /** Every wheel value, for a backup snapshot. */
    @Query("SELECT * FROM wheel_specs")
    suspend fun findAll(): List<WheelSpecEntity>

    /** ABORT: a stored measurement is never silently overwritten. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: WheelSpecEntity)
}
