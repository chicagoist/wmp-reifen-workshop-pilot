package io.github.chicagoist.wmp.ui.vin

import io.github.chicagoist.wmp.domain.vin.VinError
import io.github.chicagoist.wmp.domain.vin.WheelSpec
import java.util.Locale

/**
 * The sentences both screens share. The rules live in the domain; this file
 * only turns their verdicts and values into text.
 */
fun describeVin(errors: List<VinError>): String = errors.joinToString(" ") { error ->
    when (error) {
        VinError.WRONG_LENGTH -> "A VIN has 17 characters."
        VinError.ILLEGAL_LETTER -> "A VIN does not use the letters I, O or Q."
        VinError.NOT_ALPHANUMERIC -> "A VIN uses letters and digits only."
    }
}

/** A missing measurement stays missing; it is never shown as zero. */
fun torqueText(nm: Int?): String = nm?.let { "$it N·m" } ?: "no data"

fun pressureText(kpa: Int?): String =
    kpa?.let { String.format(Locale.GERMAN, "%.2f bar (%d kPa)", it / 100.0, it) } ?: "no data"

/** One line for a customer's vehicle row, so the values fit next to the VIN. */
fun wheelValuesLine(spec: WheelSpec): String = listOfNotNull(
    spec.tyreSize?.let { size -> "Tyre $size" },
    spec.boltCount?.let { count -> "$count bolts" },
    "Bolt torque ${torqueText(spec.boltTorqueNm)}",
    "front ${pressureText(spec.pressureFrontKpa)}",
    "rear ${pressureText(spec.pressureRearKpa)}",
).joinToString(" · ")
