package io.github.chicagoist.wmp.data.mapping

import io.github.chicagoist.wmp.data.local.VehicleDataEntity
import io.github.chicagoist.wmp.data.local.VehicleWheelSpecRow
import io.github.chicagoist.wmp.data.local.VinWmiEntity
import io.github.chicagoist.wmp.data.local.WheelSpecEntity
import io.github.chicagoist.wmp.data.vin.VinWmiRow
import io.github.chicagoist.wmp.domain.vin.BodyType
import io.github.chicagoist.wmp.domain.vin.FuelType
import io.github.chicagoist.wmp.domain.vin.VehicleData
import io.github.chicagoist.wmp.domain.vin.Vin
import io.github.chicagoist.wmp.domain.vin.VinParseResult
import io.github.chicagoist.wmp.domain.vin.WheelSpec
import io.github.chicagoist.wmp.domain.vin.WheelSpecId
import java.util.UUID

/**
 * Entity/domain conversions for the vehicle data tables.
 *
 * `toDomain` returns `null` for a cached row whose VIN no longer parses: the
 * cache is derived data, so a broken row is skipped instead of crashing. The
 * same holds for a closed choice: an unknown stored name becomes `null`, so a
 * renamed enum never breaks an old row.
 */
fun VinWmiRow.toEntity(): VinWmiEntity = VinWmiEntity(
    wmi = wmi,
    manufacturerName = manufacturerName,
    manufacturerCommonName = manufacturerCommonName,
    countryName = countryName,
    vehicleType = vehicleType,
)

fun VehicleDataEntity.toDomain(): VehicleData? {
    val vin = when (val parsed = Vin.parse(this.vin)) {
        is VinParseResult.Valid -> parsed.vin
        is VinParseResult.Invalid -> return null
    }
    return VehicleData(
        vin = vin,
        make = make,
        model = model,
        modelYear = modelYear,
        vehicleType = vehicleType,
        series = series,
        plantCountry = plantCountry,
        wmiManufacturer = wmiManufacturer,
        wmiCountry = wmiCountry,
        decodedOnline = true,
        decodedAt = decodedAtUtc.toUtcInstant(),
    )
}

fun VehicleData.toEntity(): VehicleDataEntity = VehicleDataEntity(
    vin = vin.value,
    wmi = vin.wmi,
    make = make,
    model = model,
    modelYear = modelYear,
    vehicleType = vehicleType,
    series = series,
    plantCountry = plantCountry,
    wmiManufacturer = wmiManufacturer,
    wmiCountry = wmiCountry,
    decodedAtUtc = decodedAt.toUtcEpochMilli(),
)

fun VehicleWheelSpecRow.toDomain(): WheelSpec = WheelSpec(
    id = WheelSpecId(UUID.fromString(id)),
    make = make,
    model = model,
    modelYear = modelYear,
    bodyType = bodyType.toBodyType(),
    fuelType = fuelType.toFuelType(),
    tyreSize = tyreSize,
    boltCount = boltCount,
    boltTorqueNm = boltTorqueNm,
    pressureFrontKpa = pressureFrontKpa,
    pressureRearKpa = pressureRearKpa,
    sourceNote = sourceNote,
    sourceUrl = sourceUrl,
    enteredAt = enteredAtUtc.toUtcInstant(),
)

fun WheelSpecEntity.toDomain(): WheelSpec = WheelSpec(
    id = WheelSpecId(UUID.fromString(id)),
    make = make,
    model = model,
    modelYear = modelYear,
    bodyType = bodyType.toBodyType(),
    fuelType = fuelType.toFuelType(),
    tyreSize = tyreSize,
    boltCount = boltCount,
    boltTorqueNm = boltTorqueNm,
    pressureFrontKpa = pressureFrontKpa,
    pressureRearKpa = pressureRearKpa,
    sourceNote = sourceNote,
    sourceUrl = sourceUrl,
    enteredAt = enteredAtUtc.toUtcInstant(),
)

fun WheelSpec.toEntity(): WheelSpecEntity = WheelSpecEntity(
    id = id.value.toString(),
    make = make,
    model = model,
    modelYear = modelYear,
    bodyType = bodyType?.name,
    fuelType = fuelType?.name,
    tyreSize = tyreSize,
    boltCount = boltCount,
    boltTorqueNm = boltTorqueNm,
    pressureFrontKpa = pressureFrontKpa,
    pressureRearKpa = pressureRearKpa,
    sourceNote = sourceNote,
    sourceUrl = sourceUrl,
    enteredAtUtc = enteredAt.toUtcEpochMilli(),
)

private fun String?.toBodyType(): BodyType? =
    this?.let { name -> BodyType.entries.firstOrNull { it.name == name } }

private fun String?.toFuelType(): FuelType? =
    this?.let { name -> FuelType.entries.firstOrNull { it.name == name } }
