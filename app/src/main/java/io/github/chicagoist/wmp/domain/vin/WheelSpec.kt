package io.github.chicagoist.wmp.domain.vin

import java.time.Instant
import java.util.UUID

@JvmInline
value class WheelSpecId(val value: UUID) {
    companion object {
        fun random(): WheelSpecId = WheelSpecId(UUID.randomUUID())
    }
}

/**
 * The body shapes the manual form offers.
 *
 * The list is a closed set of English workshop words, not a legal vehicle
 * classification: the owner picks one or leaves the field empty. The stored
 * value is the enum name, so a renamed label never changes the database.
 */
enum class BodyType(val label: String) {
    SALOON("Saloon"),
    HATCHBACK("Hatchback"),
    ESTATE("Estate"),
    SUV("SUV / off-road"),
    COUPE("Coupé"),
    CONVERTIBLE("Convertible"),
    VAN("Van"),
    PICKUP("Pickup"),
}

/** The fuel types the manual form offers, as a closed list of workshop words. */
enum class FuelType(val label: String) {
    PETROL("Petrol"),
    DIESEL("Diesel"),
    LPG_CNG("LPG / CNG"),
    HYBRID("Hybrid"),
    PLUG_IN_HYBRID("Plug-in hybrid"),
    ELECTRIC("Electric"),
}

/**
 * Wheel data of one make, model and optional model year.
 *
 * Every number and every text is nullable: a source can give a tyre size
 * without a torque, and a missing measurement must stay missing. Nothing here
 * is derived, defaulted or guessed.
 *
 * A record is append-only. A newer record for the same make, model and year
 * supersedes an older one; the older row stays in the database, so a workshop
 * can see that a value changed and when.
 */
data class WheelSpec(
    val id: WheelSpecId,
    val make: String,
    val model: String,
    val modelYear: Int?,
    val bodyType: BodyType?,
    val fuelType: FuelType?,
    val tyreSize: String?,
    val boltCount: Int?,
    val boltTorqueNm: Int?,
    val pressureFrontKpa: Int?,
    val pressureRearKpa: Int?,
    val sourceNote: String,
    val sourceUrl: String?,
    val enteredAt: Instant,
)

/** What a user or an import wants to store. */
data class WheelSpecDraft(
    val make: String,
    val model: String,
    val modelYear: Int? = null,
    val bodyType: BodyType? = null,
    val fuelType: FuelType? = null,
    val tyreSize: String? = null,
    val boltCount: Int? = null,
    val boltTorqueNm: Int? = null,
    val pressureFrontKpa: Int? = null,
    val pressureRearKpa: Int? = null,
    val sourceNote: String,
    val sourceUrl: String? = null,
)

enum class WheelSpecField {
    BOLT_COUNT,
    TORQUE,
    PRESSURE_FRONT,
    PRESSURE_REAR,
}

sealed interface WheelSpecValidationError {
    data object NoValues : WheelSpecValidationError
    data object MakeOrModelRequired : WheelSpecValidationError
    data class NotPositive(val field: WheelSpecField) : WheelSpecValidationError
    data object SourceNoteRequired : WheelSpecValidationError
}

/**
 * The rules the pilot can justify from its own project rules:
 *
 * - the make and the model must be present, because they are the key a value
 *   is found by;
 * - at least one value must be present, because an empty record teaches
 *   nothing; a tyre size or a bolt count counts as a value, not only a number;
 * - a stored number must be greater than zero, because zero is not a
 *   measurement;
 * - the source must be written down, because a number without a source cannot
 *   be trusted in a workshop. A page in the workshop journal is a source.
 *
 * There is deliberately no plausibility range (for example "80–200 N·m") and
 * no tyre-size format check: no verified, versioned rule source exists for
 * them yet, and an invented rule would reject correct vehicles.
 */
object WheelSpecValidator {

    fun validate(draft: WheelSpecDraft): List<WheelSpecValidationError> = buildList {
        val hasValue = draft.boltTorqueNm != null ||
            draft.pressureFrontKpa != null ||
            draft.pressureRearKpa != null ||
            draft.boltCount != null ||
            draft.tyreSize?.isNotBlank() == true
        if (!hasValue) {
            add(WheelSpecValidationError.NoValues)
        }
        if (draft.make.isBlank() || draft.model.isBlank()) {
            add(WheelSpecValidationError.MakeOrModelRequired)
        }
        if (draft.boltCount != null && draft.boltCount <= 0) {
            add(WheelSpecValidationError.NotPositive(WheelSpecField.BOLT_COUNT))
        }
        if (draft.boltTorqueNm != null && draft.boltTorqueNm <= 0) {
            add(WheelSpecValidationError.NotPositive(WheelSpecField.TORQUE))
        }
        if (draft.pressureFrontKpa != null && draft.pressureFrontKpa <= 0) {
            add(WheelSpecValidationError.NotPositive(WheelSpecField.PRESSURE_FRONT))
        }
        if (draft.pressureRearKpa != null && draft.pressureRearKpa <= 0) {
            add(WheelSpecValidationError.NotPositive(WheelSpecField.PRESSURE_REAR))
        }
        if (draft.sourceNote.isBlank()) {
            add(WheelSpecValidationError.SourceNoteRequired)
        }
    }

    fun normalize(draft: WheelSpecDraft): WheelSpecDraft = draft.copy(
        make = draft.make.trim(),
        model = draft.model.trim(),
        tyreSize = draft.tyreSize?.trim()?.takeUnless { it.isEmpty() },
        sourceNote = draft.sourceNote.trim(),
        sourceUrl = draft.sourceUrl?.trim()?.takeUnless { it.isEmpty() },
    )
}

sealed interface WheelSpecSaveResult {
    data class Saved(val spec: WheelSpec) : WheelSpecSaveResult
    data class Rejected(val errors: List<WheelSpecValidationError>) : WheelSpecSaveResult
}
