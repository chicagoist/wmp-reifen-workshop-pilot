package io.github.chicagoist.wmp.domain.vin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VinTest {

    @Test
    fun `a valid vin is trimmed, upper-cased and keeps its wmi`() {
        val result = Vin.parse("  wbadT43452g296706 ")

        assertTrue(result is VinParseResult.Valid)
        val vin = (result as VinParseResult.Valid).vin
        assertEquals("WBADT43452G296706", vin.value)
        assertEquals("WBA", vin.wmi)
    }

    @Test
    fun `a short vin is refused`() {
        val result = Vin.parse("WBADT43452G29670")

        assertEquals(listOf(VinError.WRONG_LENGTH), (result as VinParseResult.Invalid).errors)
    }

    @Test
    fun `the letters i o and q are refused`() {
        for (letter in listOf('I', 'O', 'Q')) {
            val result = Vin.parse("WBADT43452G29670$letter")

            assertTrue("$letter must be refused", result is VinParseResult.Invalid)
            assertTrue(
                (result as VinParseResult.Invalid).errors.contains(VinError.ILLEGAL_LETTER),
            )
        }
    }

    @Test
    fun `a hyphen is refused and a blank input is the wrong length`() {
        assertEquals(
            listOf(VinError.NOT_ALPHANUMERIC),
            (Vin.parse("WBADT43452G2967-6") as VinParseResult.Invalid).errors,
        )
        assertEquals(
            listOf(VinError.WRONG_LENGTH),
            (Vin.parse("   ") as VinParseResult.Invalid).errors,
        )
    }
}
