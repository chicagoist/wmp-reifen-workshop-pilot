package io.github.chicagoist.wmp.domain.vin

/**
 * A vehicle identification number.
 *
 * Only the two rules of ISO 3779 that need no external table are enforced:
 * seventeen characters, and the letters I, O and Q are not used. The check
 * digit at position 9 is *not* a rejection reason: vPIC reports it as a hint,
 * and a wrong digit must never hide the vehicle data behind it.
 */
@JvmInline
value class Vin private constructor(val value: String) {

    /** World Manufacturer Identifier, the first three characters. */
    val wmi: String get() = value.take(WMI_LENGTH)

    companion object {
        const val LENGTH = 17
        const val WMI_LENGTH = 3

        private val ILLEGAL_LETTERS = setOf('I', 'O', 'Q')

        fun parse(input: String): VinParseResult {
            val normalized = input.trim().uppercase()
            val errors = buildList {
                if (normalized.length != LENGTH) {
                    add(VinError.WRONG_LENGTH)
                }
                if (normalized.any { it in ILLEGAL_LETTERS }) {
                    add(VinError.ILLEGAL_LETTER)
                }
                if (normalized.any { it !in '0'..'9' && it !in 'A'..'Z' }) {
                    add(VinError.NOT_ALPHANUMERIC)
                }
            }
            return if (errors.isEmpty()) {
                VinParseResult.Valid(Vin(normalized))
            } else {
                VinParseResult.Invalid(errors)
            }
        }
    }
}

enum class VinError {
    WRONG_LENGTH,
    ILLEGAL_LETTER,
    NOT_ALPHANUMERIC,
}

sealed interface VinParseResult {
    data class Valid(val vin: Vin) : VinParseResult
    data class Invalid(val errors: List<VinError>) : VinParseResult
}
