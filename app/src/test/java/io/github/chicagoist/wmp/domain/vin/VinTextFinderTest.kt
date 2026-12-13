package io.github.chicagoist.wmp.domain.vin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VinTextFinderTest {

    @Test
    fun `a plain line is a candidate`() {
        assertEquals(
            listOf("WBADT43452G296706"),
            VinTextFinder.candidates("WBADT43452G296706"),
        )
    }

    @Test
    fun `spaces inside the number are ignored`() {
        assertEquals(
            listOf("WBADT43452G296706"),
            VinTextFinder.candidates("Fahrgestellnummer: WBA DT43 452G 2967 06"),
        )
    }

    @Test
    fun `the label Fahrgestellnummer is not a VIN`() {
        // Exactly 17 letters, but a VIN always carries digits.
        assertTrue(VinTextFinder.candidates("Fahrgestellnummer").isEmpty())
    }

    @Test
    fun `an O read as a letter becomes a zero`() {
        // The VIN alphabet has no O, so this is the only reading of the line.
        assertEquals(
            listOf("WBADT43452G296706"),
            VinTextFinder.candidates("WBADT43452G2967O6"),
        )
    }

    @Test
    fun `an I read as a letter becomes a one`() {
        assertEquals(
            listOf("1FTFW1ET5DFC10312"),
            VinTextFinder.candidates("IFTFWIET5DFCI03I2"),
        )
    }

    @Test
    fun `a cut out of a longer word is not accepted`() {
        // On a sticker this would return a plausible but wrong identifier, so
        // a hyphen, a slash or another word ends the candidate.
        assertTrue(VinTextFinder.candidates("NrWBADT43452G296706DE").isEmpty())
        assertTrue(VinTextFinder.candidates("WBA-DT43-452G-2967-06").isEmpty())
    }

    @Test
    fun `a tyre size line gives nothing`() {
        assertTrue(VinTextFinder.candidates("205/55 R16 91V").isEmpty())
        assertNull(VinTextFinder.best("Reifen 205/55 R16 91V"))
    }

    @Test
    fun `a short number is no candidate`() {
        assertTrue(VinTextFinder.candidates("WBADT43452G2967").isEmpty())
    }

    @Test
    fun `a candidate with a valid check digit wins over an earlier one`() {
        // The first line is 17 legal characters, but its check digit is wrong.
        val text = "ABCDEFGHJKLMNPRS1\n1HGCM82633A004352"

        assertEquals(
            listOf("ABCDEFGHJKLMNPRS1", "1HGCM82633A004352"),
            VinTextFinder.candidates(text),
        )
        assertEquals("1HGCM82633A004352", VinTextFinder.best(text))
    }

    @Test
    fun `without a valid check digit the first candidate still wins`() {
        // The check digit is a hint: a European VIN may not carry one.
        assertEquals("ABCDEFGHJKLMNPRS1", VinTextFinder.best("ABCDEFGHJKLMNPRS1"))
        assertEquals("WBADT43452G296706", VinTextFinder.best("WBADT43452G296706"))
    }

    @Test
    fun `repeated readings of the same VIN are returned once`() {
        val text = "WBADT43452G296706\nWBADT43452G296706"

        assertEquals(listOf("WBADT43452G296706"), VinTextFinder.candidates(text))
    }
}
