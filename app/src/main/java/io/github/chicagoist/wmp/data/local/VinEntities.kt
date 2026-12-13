package io.github.chicagoist.wmp.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One row of the bundled WMI list: the first three VIN characters mapped to a
 * manufacturer, a plant country and a vehicle type.
 *
 * The list is a cut of the vendor database the owner received as a test
 * variant before purchase. It holds 6 WMIs; the app seeds it once and reads it
 * for every lookup, offline included.
 */
@Entity(tableName = "vin_wmi")
data class VinWmiEntity(
    @PrimaryKey val wmi: String,
    val manufacturerName: String,
    val manufacturerCommonName: String?,
    val countryName: String?,
    val vehicleType: String?,
)

/**
 * The local cache of vPIC answers, one row per VIN.
 *
 * Only answers that came from vPIC are stored here: a record built from the
 * bundled list alone would stop the app from asking again.
 */
@Entity(tableName = "vehicle_vin_cache")
data class VehicleDataEntity(
    @PrimaryKey val vin: String,
    val wmi: String?,
    val make: String?,
    val model: String?,
    val modelYear: Int?,
    val vehicleType: String?,
    val series: String?,
    val plantCountry: String?,
    val wmiManufacturer: String?,
    val wmiCountry: String?,
    val decodedAtUtc: Long,
)

/**
 * One stored wheel value together with the VIN it belongs to.
 *
 * It is the row of the DAO join between `wheel_specs` and the VIN cache, not a
 * table of its own.
 */
data class VehicleWheelSpecRow(
    val vin: String,
    val id: String,
    val make: String,
    val model: String,
    val modelYear: Int?,
    val bodyType: String?,
    val fuelType: String?,
    val tyreSize: String?,
    val boltCount: Int?,
    val boltTorqueNm: Int?,
    val pressureFrontKpa: Int?,
    val pressureRearKpa: Int?,
    val sourceNote: String,
    val sourceUrl: String?,
    val enteredAtUtc: Long,
)

/**
 * Wheel data for one make, model and optional model year: tyre size, bolt
 * count, bolt torque and the tyre pressures. The rows are append-only: a
 * correction is a new row, and the newest row for a key wins.
 *
 * A closed choice such as the body type is stored by its enum name; an unknown
 * name reads back as `null` instead of crashing.
 */
@Entity(tableName = "wheel_specs", indices = [Index(value = ["make", "model"])])
data class WheelSpecEntity(
    @PrimaryKey val id: String,
    val make: String,
    val model: String,
    val modelYear: Int?,
    val bodyType: String?,
    val fuelType: String?,
    val tyreSize: String?,
    val boltCount: Int?,
    val boltTorqueNm: Int?,
    val pressureFrontKpa: Int?,
    val pressureRearKpa: Int?,
    val sourceNote: String,
    val sourceUrl: String?,
    val enteredAtUtc: Long,
)
