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
 * Wheel bolt torque and tyre pressures of one make and model.
 *
 * The three numbers are nullable: a source can give a torque without a
 * pressure, and a missing measurement must stay missing. Nothing here is
 * derived, defaulted or guessed.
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
    val boltTorqueNm: Int? = null,
    val pressureFrontKpa: Int? = null,
    val pressureRearKpa: Int? = null,
    val sourceNote: String,
    val sourceUrl: String? = null,
)

enum class WheelSpecField {
    TORQUE,
    PRESSURE_FRONT,
    PRESSURE_REAR,
}

sealed interface WheelSpecValidationError {
    data object NoValues : WheelSpecValidationError
    data class NotPositive(val field: WheelSpecField) : WheelSpecValidationError
    data object SourceNoteRequired : WheelSpecValidationError
}

/**
 * The rules the pilot can justify from its own project rules:
 *
 * - at least one value must be present, because an empty record teaches nothing;
 * - a stored value must be greater than zero, because zero is not a measurement;
 * - the source must be written down, because a number without a source cannot
 *   be trusted in a workshop.
 *
 * There is deliberately no plausibility range (for example "80–200 N·m"): no
 * verified, versioned rule source exists for it yet, and an invented range
 * would reject correct vehicles.
 */
object WheelSpecValidator {

    fun validate(draft: WheelSpecDraft): List<WheelSpecValidationError> = buildList {
        if (draft.boltTorqueNm == null && draft.pressureFrontKpa == null && draft.pressureRearKpa == null) {
            add(WheelSpecValidationError.NoValues)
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
        sourceNote = draft.sourceNote.trim(),
        sourceUrl = draft.sourceUrl?.trim()?.takeUnless { it.isEmpty() },
    )
}

sealed interface WheelSpecSaveResult {
    data class Saved(val spec: WheelSpec) : WheelSpecSaveResult
    data class Rejected(val errors: List<WheelSpecValidationError>) : WheelSpecSaveResult
}
