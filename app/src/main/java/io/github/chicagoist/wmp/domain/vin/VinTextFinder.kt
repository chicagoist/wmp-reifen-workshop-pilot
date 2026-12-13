package io.github.chicagoist.wmp.domain.vin

/**
 * Finds a VIN in text the camera read from a vehicle.
 *
 * The rules come from ISO 3779, not from a guess:
 *
 * - the letters I, O and Q do not occur in a VIN, so an OCR "O" is a zero and
 *   an "I" is a one;
 * - spaces are dropped, because a plate prints the VIN in groups;
 * - any other character (hyphen, slash, colon) ends a candidate: a 17-character
 *   cut out of a longer run would be a plausible but wrong identifier, so it is
 *   refused rather than guessed;
 * - a candidate must contain a digit. The German label "Fahrgestellnummer" is
 *   exactly 17 letters and would otherwise look like a VIN.
 *
 * [best] prefers a candidate whose check digit matches ISO 3779. That check is
 * a *hint*, exactly as in [Vin]: a European VIN may carry an arbitrary
 * character in position 9, so a failed check never rejects a candidate and the
 * first one still wins when none passes.
 *
 * The reading is only a shortcut for typing. The field stays editable, so a
 * wrong reading costs a correction, never a wrong lookup.
 */
object VinTextFinder {

    private val VIN_ALPHABET = Regex("[A-HJ-NPR-Z0-9]{17}")

    /** Every 17-character candidate, in the order it appears in the text. */
    fun candidates(text: String): List<String> {
        val found = LinkedHashSet<String>()
        for (line in text.lines()) {
            for (run in runsOf(line)) {
                val compact = run.filterNot { character -> character.isWhitespace() }
                if (compact.length != Vin.LENGTH) continue
                if (!VIN_ALPHABET.matches(compact)) continue
                if (compact.none { character -> character.isDigit() }) continue
                found.add(compact)
            }
        }
        return found.toList()
    }

    /** The candidate to use, or `null` when the text holds no VIN. */
    fun best(text: String): String? {
        val candidates = candidates(text)
        return candidates.firstOrNull { hasValidCheckDigit(it) } ?: candidates.firstOrNull()
    }

    /**
     * The parts of a line that a VIN can sit in: spaces stay (they only group
     * the characters), every other non-alphanumeric character ends a part.
     */
    private fun runsOf(line: String): List<String> {
        val runs = mutableListOf<String>()
        val run = StringBuilder()

        fun flush() {
            if (run.isNotEmpty()) {
                runs.add(run.toString())
                run.clear()
            }
        }

        for (character in line.uppercase()) {
            when {
                character == 'O' || character == 'Q' -> run.append('0')
                character == 'I' -> run.append('1')
                character in 'A'..'Z' || character in '0'..'9' -> run.append(character)
                character.isWhitespace() -> run.append(' ')
                else -> flush()
            }
        }
        flush()
        return runs
    }

    private fun hasValidCheckDigit(vin: String): Boolean {
        var sum = 0
        for (index in 0 until Vin.LENGTH) {
            val value = VALUES[vin[index]] ?: return false
            sum += value * WEIGHTS[index]
        }
        val remainder = sum % 11
        val expected = if (remainder == 10) 'X' else '0' + remainder
        return vin[CHECK_DIGIT_INDEX] == expected
    }

    private const val CHECK_DIGIT_INDEX = 8

    /** Position weights of ISO 3779; the check digit itself has weight zero. */
    private val WEIGHTS = intArrayOf(8, 7, 6, 5, 4, 3, 2, 10, 0, 9, 8, 7, 6, 5, 4, 3, 2)

    /** Transliteration table of ISO 3779. */
    private val VALUES: Map<Char, Int> = buildMap {
        ('0'..'9').forEachIndexed { index, character -> put(character, index) }
        listOf(
            'A' to 1, 'B' to 2, 'C' to 3, 'D' to 4, 'E' to 5, 'F' to 6, 'G' to 7, 'H' to 8,
            'J' to 1, 'K' to 2, 'L' to 3, 'M' to 4, 'N' to 5, 'P' to 7, 'R' to 9, 'S' to 2,
            'T' to 3, 'U' to 4, 'V' to 5, 'W' to 6, 'X' to 7, 'Y' to 8, 'Z' to 9,
        ).forEach { (character, value) -> put(character, value) }
    }
}
