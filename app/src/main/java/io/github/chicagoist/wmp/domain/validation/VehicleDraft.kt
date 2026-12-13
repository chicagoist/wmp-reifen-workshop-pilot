package io.github.chicagoist.wmp.domain.validation

import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.model.Vehicle
import io.github.chicagoist.wmp.domain.vin.Vin
import io.github.chicagoist.wmp.domain.vin.VinError
import io.github.chicagoist.wmp.domain.vin.VinParseResult

/**
 * Input needed to create a vehicle. The customer association is optional by
 * design, and so is the VIN: a workshop knows some vehicles by plate only.
 */
data class VehicleDraft(
    val customerId: CustomerId? = null,
    val description: String,
    val registrationPlate: String? = null,
    val vin: String? = null,
)

enum class VehicleField {
    DESCRIPTION,
    REGISTRATION_PLATE,
    VIN,
}

sealed interface VehicleValidationError {
    val field: VehicleField

    data class Required(override val field: VehicleField) : VehicleValidationError

    /** The VIN rules of [Vin] rejected the typed characters. */
    data class InvalidVin(val errors: List<VinError>) : VehicleValidationError {
        override val field: VehicleField get() = VehicleField.VIN
    }
}

object VehicleValidator {

    fun validate(draft: VehicleDraft): List<VehicleValidationError> = buildList {
        if (draft.description.isBlank()) {
            add(VehicleValidationError.Required(VehicleField.DESCRIPTION))
        }
        val vin = draft.vin?.trim()?.takeUnless { it.isEmpty() }
        if (vin != null) {
            val errors = when (val parsed = Vin.parse(vin)) {
                is VinParseResult.Valid -> emptyList()
                is VinParseResult.Invalid -> parsed.errors
            }
            if (errors.isNotEmpty()) {
                add(VehicleValidationError.InvalidVin(errors))
            }
        }
    }

    fun normalize(draft: VehicleDraft): VehicleDraft = draft.copy(
        description = draft.description.trim(),
        registrationPlate = draft.registrationPlate?.trim()?.takeUnless { it.isEmpty() },
        vin = draft.vin?.trim()?.uppercase()?.takeUnless { it.isEmpty() },
    )
}

sealed interface VehicleCreation {
    data class Created(val vehicle: Vehicle) : VehicleCreation
    data class Rejected(val errors: List<VehicleValidationError>) : VehicleCreation
}
