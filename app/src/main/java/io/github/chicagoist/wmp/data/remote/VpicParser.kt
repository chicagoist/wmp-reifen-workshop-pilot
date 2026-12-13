package io.github.chicagoist.wmp.data.remote

import io.github.chicagoist.wmp.domain.vin.DecodedVehicle
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Reads the single result object of a vPIC `DecodeVinValuesExtended` answer.
 *
 * vPIC answers with 154 fields, most of them empty strings for a European car.
 * Only the fields the pilot shows are read, and an empty string becomes `null`
 * so a missing value is never displayed as text or as zero.
 */
object VpicParser {

    fun parse(body: String): DecodedVehicle? {
        val results = Json.parseToJsonElement(body).jsonObject["Results"]?.jsonArray ?: return null
        val row = results.firstOrNull()?.jsonObject ?: return null

        val errorCode = row.text("ErrorCode")
        val hints = if (errorCode == null || errorCode == "0") {
            emptyList()
        } else {
            listOfNotNull(row.text("ErrorText"))
        }

        return DecodedVehicle(
            make = row.text("Make"),
            model = row.text("Model"),
            modelYear = row.text("ModelYear")?.toIntOrNull(),
            vehicleType = row.text("VehicleType"),
            series = row.text("Series"),
            plantCountry = row.text("PlantCountry"),
            hints = hints,
        )
    }

    private fun JsonObject.text(key: String): String? =
        this[key]?.jsonPrimitive?.contentOrNull?.trim()?.takeUnless { it.isEmpty() }
}
