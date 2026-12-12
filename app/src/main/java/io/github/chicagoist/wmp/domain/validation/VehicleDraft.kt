package io.github.chicagoist.wmp.domain.validation

import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.model.Vehicle

/** Input needed to create a vehicle. The customer association is optional by design. */
data class VehicleDraft(
    val customerId: CustomerId? = null,
    val description: String,
    val registrationPlate: String? = null,
)

enum class VehicleField {
    DESCRIPTION,
    REGISTRATION_PLATE,
}

sealed interface VehicleValidationError {
    val field: VehicleField

    data class Required(override val field: VehicleField) : VehicleValidationError
}

object VehicleValidator {

    fun validate(draft: VehicleDraft): List<VehicleValidationError> = buildList {
        if (draft.description.isBlank()) {
            add(VehicleValidationError.Required(VehicleField.DESCRIPTION))
        }
    }

    fun normalize(draft: VehicleDraft): VehicleDraft = draft.copy(
        description = draft.description.trim(),
        registrationPlate = draft.registrationPlate?.trim()?.takeUnless { it.isEmpty() },
    )
}

sealed interface VehicleCreation {
    data class Created(val vehicle: Vehicle) : VehicleCreation
    data class Rejected(val errors: List<VehicleValidationError>) : VehicleCreation
}
