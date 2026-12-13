package io.github.chicagoist.wmp.data.vin

import android.content.res.AssetManager

/** Where the WMI rows come from when the table is empty. */
fun interface VinWmiSeeder {
    suspend fun rows(): List<VinWmiRow>
}

/** Reads the bundled `vin_cut` files from the APK assets. */
class AssetVinCutSource(
    private val assets: AssetManager,
    private val directory: String = "vin_cut",
) : VinWmiSeeder {

    override suspend fun rows(): List<VinWmiRow> = VinCutParser.parse(
        wmiCsv = read("vin_wmi.csv"),
        manufacturerCsv = read("vin_manufacturer.csv"),
        countriesCsv = read("vin_country.csv"),
        vehicleTypesCsv = read("vin_vehicle_type.csv"),
    )

    private fun read(name: String): String =
        assets.open("$directory/$name").bufferedReader().use { it.readText() }
}
