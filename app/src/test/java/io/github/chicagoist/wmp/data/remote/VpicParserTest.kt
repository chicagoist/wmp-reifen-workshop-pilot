package io.github.chicagoist.wmp.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VpicParserTest {

    @Test
    fun `the fields the screen shows are read`() {
        val body = """
            {"Count":154,"Message":"Results returned successfully","Results":[{"Make":"BMW","Model":"525i","ModelYear":"2002","VehicleType":"PASSENGER CAR","Series":"5-Series","PlantCountry":"GERMANY","ErrorCode":"0","ErrorText":"0 - VIN decoded clean."}]}
        """.trimIndent()

        val decoded = VpicParser.parse(body)!!

        assertEquals("BMW", decoded.make)
        assertEquals("525i", decoded.model)
        assertEquals(2002, decoded.modelYear)
        assertEquals("PASSENGER CAR", decoded.vehicleType)
        assertEquals("5-Series", decoded.series)
        assertEquals("GERMANY", decoded.plantCountry)
        assertTrue(decoded.hints.isEmpty())
    }

    @Test
    fun `an empty field becomes null and an error code becomes a hint`() {
        val body = """
            {"Count":1,"Results":[{"Make":"","Model":"","ModelYear":"","VehicleType":"","Series":"","PlantCountry":"","ErrorCode":"6","ErrorText":"6 - Incomplete VIN."}]}
        """.trimIndent()

        val decoded = VpicParser.parse(body)!!

        assertNull(decoded.make)
        assertNull(decoded.model)
        assertNull(decoded.modelYear)
        assertEquals(listOf("6 - Incomplete VIN."), decoded.hints)
    }

    @Test
    fun `an answer without a result row is not decoded`() {
        assertNull(VpicParser.parse("""{"Count":0,"Message":"No result","Results":[]}"""))
    }
}
