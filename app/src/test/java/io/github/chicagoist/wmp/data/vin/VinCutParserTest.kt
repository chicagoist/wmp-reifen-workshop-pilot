package io.github.chicagoist.wmp.data.vin

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

class VinCutParserTest {

    @Test
    fun `the wmi rows are resolved against the three lookup tables`() {
        val rows = VinCutParser.parse(
            wmiCsv = """
                "30","WBY","14","1","3"
                "351","JM1","71","1","4"
                "352","jm2","71","2","4"
            """.trimIndent(),
            manufacturerCsv = """
                "14","BMW M GMBH","BMW","3"
                "71","Mazda Motor Corporation","Mazda","4"
            """.trimIndent(),
            countriesCsv = """
                "3","Germany"
                "4","Japan"
            """.trimIndent(),
            vehicleTypesCsv = """
                "1","Passenger Car"
                "2","Truck "
            """.trimIndent(),
        )

        assertEquals(3, rows.size)
        assertEquals(
            VinWmiRow(
                wmi = "WBY",
                manufacturerName = "BMW M GMBH",
                manufacturerCommonName = "BMW",
                countryName = "Germany",
                vehicleType = "Passenger Car",
            ),
            rows.first(),
        )
        assertEquals("JM2", rows[2].wmi)
        assertEquals("Truck", rows[2].vehicleType)
        assertEquals("Japan", rows[2].countryName)
    }

    @Test
    fun `a row whose manufacturer is missing is skipped`() {
        val rows = VinCutParser.parse(
            wmiCsv = """
                "30","WBY","14","1","3"
                "31","ZZZ","999","1","3"
            """.trimIndent(),
            manufacturerCsv = """"14","BMW M GMBH","BMW","3"""",
            countriesCsv = """"3","Germany"""",
            vehicleTypesCsv = """"1","Passenger Car"""",
        )

        assertEquals(listOf("WBY"), rows.map { it.wmi })
    }

    @Test
    fun `the bundled test database yields its six wmi rows`() {
        val directory = File("src/main/assets/vin_cut")
        assumeTrue("bundled assets not found at ${directory.absolutePath}", directory.isDirectory)

        val rows = VinCutParser.parse(
            wmiCsv = File(directory, "vin_wmi.csv").readText(),
            manufacturerCsv = File(directory, "vin_manufacturer.csv").readText(),
            countriesCsv = File(directory, "vin_country.csv").readText(),
            vehicleTypesCsv = File(directory, "vin_vehicle_type.csv").readText(),
        )

        assertEquals(6, rows.size)
        assertEquals(
            listOf("WBY", "WBS", "JM1", "JM2", "JM3", "JC1"),
            rows.map { it.wmi },
        )
        assertEquals("BMW M GMBH", rows.first().manufacturerName)
        assertEquals("BMW", rows.first().manufacturerCommonName)
        assertEquals("Germany", rows.first().countryName)
        assertEquals("Passenger Car", rows.first().vehicleType)
        assertEquals("Mazda", rows.last().manufacturerCommonName)
    }
}
