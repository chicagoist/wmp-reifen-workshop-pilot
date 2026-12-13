package io.github.chicagoist.wmp.domain.vin

import java.time.Instant

/**
 * What the app knows about one vehicle, and how it knows it.
 *
 * Every field is nullable because the sources do not answer everything: vPIC
 * returns a maker and a model for most European cars, the bundled WMI list
 * returns the maker and the plant country, and neither returns a torque or a
 * tyre pressure. A missing value stays `null`; it is never rendered as zero.
 *
 * [decodedOnline] records whether vPIC answered. A record with `false` was
 * built from the bundled list only and is not written to the cache, so the
 * next lookup asks vPIC again.
 */
data class VehicleData(
    val vin: Vin,
    val make: String?,
    val model: String?,
    val modelYear: Int?,
    val vehicleType: String?,
    val series: String?,
    val plantCountry: String?,
    val wmiManufacturer: String?,
    val wmiCountry: String?,
    val decodedOnline: Boolean,
    val decodedAt: Instant,
    val hints: List<String> = emptyList(),
) {

    /**
     * The identity a wheel specification is stored against, or `null` when the
     * sources returned no make or no model — in that case no value can be
     * stored by model without inventing a key.
     */
    val makeAndModel: Pair<String, String>?
        get() {
            val make = make?.takeUnless { it.isBlank() } ?: return null
            val model = model?.takeUnless { it.isBlank() } ?: return null
            return make to model
        }
}
