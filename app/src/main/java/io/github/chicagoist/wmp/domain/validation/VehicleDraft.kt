package io.github.chicagoist.wmp.domain.validation

import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.model.Vehicle
import io.github.chicagoist.wmp.domain.vin.Vin
import io.github.chicagoist.wmp.domain.vin.VinError
import io.github.chicagoist.wmp.domain.vin.VinParseResult

/**
 * Input needed to create or change a vehicle.
 *
 * The customer association is optional by design. The identity is not: a
 * workshop must be able to tell two cars apart, so a vehicle needs a VIN or a
 * registration plate. A description alone is not enough.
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

    /** The VIN and the plate together. Neither one alone is the problem. */
    IDENTIFIER,
}

sealed interface VehicleValidationError {
    val field: VehicleField

    data class Required(override val field: VehicleField) : VehicleValidationError

    /** Neither a VIN nor a plate was given, so the car cannot be told apart. */
    data class IdentifierRequired(
        override val field: VehicleField = VehicleField.IDENTIFIER,
    ) : VehicleValidationError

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
        val plate = draft.registrationPlate?.trim().orEmpty()
        val vin = draft.vin?.trim().orEmpty()
        if (plate.isEmpty() && vin.isEmpty()) {
            add(VehicleValidationError.IdentifierRequired())
        }
        if (vin.isNotEmpty()) {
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

/** Outcome of a change to a stored vehicle. The identifier and creation time stay unchanged. */
sealed interface VehicleUpdate {
    data class Updated(val vehicle: Vehicle) : VehicleUpdate
    data class Rejected(val errors: List<VehicleValidationError>) : VehicleUpdate
    object NotFound : VehicleUpdate
}
