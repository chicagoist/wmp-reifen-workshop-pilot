package io.github.chicagoist.wmp.ui.vin

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.chicagoist.wmp.R
import io.github.chicagoist.wmp.domain.vin.BodyType
import io.github.chicagoist.wmp.domain.vin.FuelType
import io.github.chicagoist.wmp.domain.vin.VinError
import io.github.chicagoist.wmp.domain.vin.WheelSpec
import io.github.chicagoist.wmp.ui.text.UiText
import io.github.chicagoist.wmp.ui.text.joined
import io.github.chicagoist.wmp.ui.text.res
import java.text.NumberFormat
import java.util.Locale

/**
 * The sentences both screens share. The rules live in the domain; this file
 * only turns their verdicts and values into text in the language of the phone.
 */
fun describeVin(errors: List<VinError>): UiText = joined(
    errors.map { error ->
        when (error) {
            VinError.WRONG_LENGTH -> res(R.string.vin_error_wrong_length)
            VinError.ILLEGAL_LETTER -> res(R.string.vin_error_illegal_letter)
            VinError.NOT_ALPHANUMERIC -> res(R.string.vin_error_not_alphanumeric)
        }
    },
)

/** A missing measurement stays missing; it is never shown as zero. */
@Composable
fun torqueText(nm: Int?): String =
    nm?.let { value -> stringResource(R.string.torque_value, value) }
        ?: stringResource(R.string.value_missing)

@Composable
fun pressureText(kpa: Int?): String =
    kpa?.let { value -> stringResource(R.string.pressure_value, barText(value), value) }
        ?: stringResource(R.string.value_missing)

/** One line for a customer's vehicle row, so the values fit next to the VIN. */
@Composable
fun wheelValuesLine(spec: WheelSpec): String = listOfNotNull(
    spec.tyreSize?.let { size -> stringResource(R.string.wheel_line_tyre, size) },
    spec.boltCount?.let { count -> pluralStringResource(R.plurals.wheel_line_bolts, count, count) },
    stringResource(R.string.wheel_line_torque, torqueText(spec.boltTorqueNm)),
    stringResource(R.string.wheel_line_front, pressureText(spec.pressureFrontKpa)),
    stringResource(R.string.wheel_line_rear, pressureText(spec.pressureRearKpa)),
).joinToString(" · ")

/** The body shapes as workshop words in the language of the phone. */
@Composable
fun BodyType.label(): String = stringResource(
    when (this) {
        BodyType.SALOON -> R.string.body_saloon
        BodyType.HATCHBACK -> R.string.body_hatchback
        BodyType.ESTATE -> R.string.body_estate
        BodyType.SUV -> R.string.body_suv
        BodyType.COUPE -> R.string.body_coupe
        BodyType.CONVERTIBLE -> R.string.body_convertible
        BodyType.VAN -> R.string.body_van
        BodyType.PICKUP -> R.string.body_pickup
    },
)

/** The fuel types as workshop words in the language of the phone. */
@Composable
fun FuelType.label(): String = stringResource(
    when (this) {
        FuelType.PETROL -> R.string.fuel_petrol
        FuelType.DIESEL -> R.string.fuel_diesel
        FuelType.LPG_CNG -> R.string.fuel_lpg_cng
        FuelType.HYBRID -> R.string.fuel_hybrid
        FuelType.PLUG_IN_HYBRID -> R.string.fuel_plug_in_hybrid
        FuelType.ELECTRIC -> R.string.fuel_electric
    },
)

/**
 * Kilopascals as bar with the decimal separator of the phone, so a German
 * screen shows `2,30` and an English one `2.30`.
 */
private fun barText(kpa: Int): String = NumberFormat.getNumberInstance(Locale.getDefault()).run {
    minimumFractionDigits = 2
    maximumFractionDigits = 2
    format(kpa / 100.0)
}
