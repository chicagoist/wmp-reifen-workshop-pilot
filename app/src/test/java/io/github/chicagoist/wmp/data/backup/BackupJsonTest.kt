package io.github.chicagoist.wmp.data.backup

import io.github.chicagoist.wmp.domain.backup.BackupBundle
import io.github.chicagoist.wmp.domain.backup.BackupFormatException
import io.github.chicagoist.wmp.domain.model.Customer
import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.model.Vehicle
import io.github.chicagoist.wmp.domain.model.VehicleId
import io.github.chicagoist.wmp.domain.vin.BodyType
import io.github.chicagoist.wmp.domain.vin.FuelType
import io.github.chicagoist.wmp.domain.vin.VehicleData
import io.github.chicagoist.wmp.domain.vin.Vin
import io.github.chicagoist.wmp.domain.vin.VinParseResult
import io.github.chicagoist.wmp.domain.vin.WheelSpec
import io.github.chicagoist.wmp.domain.vin.WheelSpecId
import java.time.Instant
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupJsonTest {

    private val customerId = UUID.fromString("11111111-1111-1111-1111-111111111111")
    private val vehicleId = UUID.fromString("22222222-2222-2222-2222-222222222222")
    private val specId = UUID.fromString("33333333-3333-3333-3333-333333333333")
    private val writtenAt = Instant.parse("2026-12-14T10:00:00Z")

    @Test
    fun `a bundle survives a round trip`() {
        val bundle = bundle()

        val decoded = BackupJson.decode(BackupJson.encode(bundle))

        assertEquals(bundle, decoded)
    }

    @Test
    fun `the file names its format and schema`() {
        val text = BackupJson.encode(bundle())

        assertTrue(text.contains("\"format\": \"wmp-backup\""))
        assertTrue(text.contains("\"formatVersion\": 1"))
        assertTrue(text.contains("\"schemaVersion\": 4"))
    }

    @Test
    fun `another format is refused`() {
        val text = BackupJson.encode(bundle()).replace("\"wmp-backup\"", "\"other-app\"")

        assertThrows(BackupFormatException::class.java) { BackupJson.decode(text) }
    }

    @Test
    fun `a newer schema is refused`() {
        val text = BackupJson.encode(bundle())
            .replace(Regex("\"schemaVersion\"\\s*:\\s*\\d+"), "\"schemaVersion\": 5")

        val error = assertThrows(BackupFormatException::class.java) { BackupJson.decode(text) }

        assertTrue(error.message.orEmpty().contains("newer app"))
    }

    @Test
    fun `a file with an invalid VIN is refused`() {
        val text = BackupJson.encode(bundle())
            .replace("WBADT43452G296706", "WBADT43452G29670")

        assertThrows(BackupFormatException::class.java) { BackupJson.decode(text) }
    }

    @Test
    fun `two customers with one identifier are refused`() {
        val text = BackupJson.encode(
            bundle().copy(customers = listOf(bundle().customers.single(), bundle().customers.single())),
        )

        assertThrows(BackupFormatException::class.java) { BackupJson.decode(text) }
    }

    @Test
    fun `two cars may share a VIN, as they can in the app`() {
        val bundle = bundle()
        val second = bundle.vehicles.single().copy(
            id = VehicleId(UUID.fromString("44444444-4444-4444-4444-444444444444")),
        )
        val text = BackupJson.encode(bundle.copy(vehicles = bundle.vehicles + second))

        val decoded = BackupJson.decode(text)

        assertEquals(2, decoded.vehicles.size)
    }

    @Test
    fun `an unknown body type becomes null, not a crash`() {
        val text = BackupJson.encode(bundle()).replace("\"SALOON\"", "\"SALOON_FROM_2027\"")

        val decoded = BackupJson.decode(text)

        assertNull(decoded.wheelSpecs.single().bodyType)
    }

    @Test
    fun `broken JSON is refused`() {
        assertThrows(BackupFormatException::class.java) { BackupJson.decode("{ not json") }
    }

    private fun bundle() = BackupBundle(
        writtenAt = writtenAt,
        customers = listOf(
            Customer(
                id = CustomerId(customerId),
                displayName = "Autohaus Nord",
                notes = "Fleet customer",
                createdAt = Instant.parse("2026-11-01T10:00:00Z"),
                updatedAt = Instant.parse("2026-12-01T10:00:00Z"),
            ),
        ),
        vehicles = listOf(
            Vehicle(
                id = VehicleId(vehicleId),
                customerId = CustomerId(customerId),
                description = "BMW 320d",
                registrationPlate = "B-AB 1234",
                vin = (Vin.parse("WBADT43452G296706") as VinParseResult.Valid).vin,
                createdAt = Instant.parse("2026-11-01T10:00:00Z"),
                updatedAt = Instant.parse("2026-12-01T10:00:00Z"),
            ),
        ),
        vinCache = listOf(
            VehicleData(
                vin = (Vin.parse("WBADT43452G296706") as VinParseResult.Valid).vin,
                make = "BMW",
                model = "320d",
                modelYear = 2019,
                vehicleType = "PASSENGER CAR",
                series = "3-Series",
                plantCountry = "GERMANY",
                wmiManufacturer = "BAYERISCHE MOTOREN WERKE AG",
                wmiCountry = "GERMANY",
                decodedOnline = true,
                decodedAt = Instant.parse("2026-12-01T10:00:00Z"),
            ),
        ),
        wheelSpecs = listOf(
            WheelSpec(
                id = WheelSpecId(specId),
                make = "BMW",
                model = "320d",
                modelYear = 2019,
                bodyType = BodyType.SALOON,
                fuelType = FuelType.DIESEL,
                tyreSize = "225/45 R17",
                boltCount = 5,
                boltTorqueNm = 130,
                pressureFrontKpa = 220,
                pressureRearKpa = 240,
                sourceNote = "Door-frame label",
                sourceUrl = "https://example.org",
                enteredAt = Instant.parse("2026-12-01T10:00:00Z"),
            ),
        ),
    )
}
