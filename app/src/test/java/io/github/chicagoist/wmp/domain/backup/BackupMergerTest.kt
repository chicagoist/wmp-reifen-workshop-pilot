package io.github.chicagoist.wmp.domain.backup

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
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupMergerTest {

    private val writtenAt = Instant.parse("2026-12-14T10:00:00Z")
    private val empty = StoredBackupData(emptyList(), emptyList(), emptyList(), emptyList())

    @Test
    fun `an empty base takes every row`() {
        val customer = customer("Autohaus Nord")
        val vehicle = vehicle(owner = customer.id)
        val spec = wheelSpec()
        val cache = cached("WBADT43452G296706")

        val plan = BackupMerger.plan(
            empty,
            BackupBundle(writtenAt, listOf(customer), listOf(vehicle), listOf(cache), listOf(spec)),
        )

        assertEquals(1, plan.report.customersAdded)
        assertEquals(1, plan.report.vehiclesAdded)
        assertEquals(1, plan.report.vinRecordsAdded)
        assertEquals(1, plan.report.wheelValuesAdded)
        assertEquals(0, plan.report.skipped)
        assertTrue(plan.report.hasChanges)
        assertEquals(customer, plan.customersToInsert.single())
    }

    @Test
    fun `an older customer is skipped`() {
        val stored = customer("Old name", updated = "2026-12-10T10:00:00Z")
        val incoming = stored.copy(
            displayName = "Old but changed phone",
            updatedAt = Instant.parse("2026-12-01T10:00:00Z"),
        )

        val plan = BackupMerger.plan(stored(stored), bundle(customers = listOf(incoming)))

        assertTrue(plan.customersToUpdate.isEmpty())
        assertEquals(1, plan.report.skipped)
        assertEquals(0, plan.report.customersUpdated)
    }

    @Test
    fun `a newer customer replaces fields and keeps the creation time`() {
        val stored = customer(
            "Old name",
            createdAt = "2026-11-01T10:00:00Z",
            updated = "2026-12-10T10:00:00Z",
        )
        val incoming = customer(
            "New name",
            createdAt = "2026-11-20T10:00:00Z",
            updated = "2026-12-12T10:00:00Z",
        ).copy(id = stored.id)

        val plan = BackupMerger.plan(stored(stored), bundle(customers = listOf(incoming)))

        val updated = plan.customersToUpdate.single()
        assertEquals("New name", updated.displayName)
        assertEquals(stored.createdAt, updated.createdAt)
        assertEquals(1, plan.report.customersUpdated)
    }

    @Test
    fun `a car with the same VIN from another phone is merged, not duplicated`() {
        val storedVehicle = vehicle(updated = "2026-12-01T10:00:00Z")
        val incoming = vehicle(updated = "2026-12-05T10:00:00Z").copy(
            description = "BMW 320d xDrive",
        )

        val plan = BackupMerger.plan(
            StoredBackupData(emptyList(), listOf(storedVehicle), emptyList(), emptyList()),
            bundle(vehicles = listOf(incoming)),
        )

        assertTrue(plan.vehiclesToInsert.isEmpty())
        val updated = plan.vehiclesToUpdate.single()
        assertEquals(storedVehicle.id, updated.id)
        assertEquals("BMW 320d xDrive", updated.description)
        assertEquals(1, plan.report.vehiclesUpdated)
    }

    @Test
    fun `an older car does not replace the stored one`() {
        val storedVehicle = vehicle(updated = "2026-12-05T10:00:00Z")
        val incoming = vehicle(updated = "2026-11-01T10:00:00Z")

        val plan = BackupMerger.plan(
            StoredBackupData(emptyList(), listOf(storedVehicle), emptyList(), emptyList()),
            bundle(vehicles = listOf(incoming)),
        )

        assertTrue(plan.vehiclesToUpdate.isEmpty())
        assertEquals(1, plan.report.skipped)
    }

    @Test
    fun `an owner link that exists nowhere becomes null`() {
        val unknownOwner = CustomerId.random()
        val incoming = vehicle(owner = unknownOwner)

        val plan = BackupMerger.plan(empty, bundle(vehicles = listOf(incoming)))

        assertNull(plan.vehiclesToInsert.single().customerId)
    }

    @Test
    fun `an owner from the file is kept`() {
        val customer = customer("Autohaus Nord")
        val incoming = vehicle(owner = customer.id)

        val plan = BackupMerger.plan(
            empty,
            bundle(customers = listOf(customer), vehicles = listOf(incoming)),
        )

        assertEquals(customer.id, plan.vehiclesToInsert.single().customerId)
    }

    @Test
    fun `a wheel value with the same identifier is not added twice`() {
        val storedSpec = wheelSpec()
        val newSpec = wheelSpec(make = "Audi", model = "A4 Avant")

        val plan = BackupMerger.plan(
            StoredBackupData(emptyList(), emptyList(), emptyList(), listOf(storedSpec)),
            bundle(specs = listOf(storedSpec, newSpec)),
        )

        val inserted = plan.wheelValuesToInsert.single()
        assertEquals(newSpec.id, inserted.id)
        assertEquals(1, plan.report.skipped)
    }

    @Test
    fun `a newer VIN answer replaces the old one`() {
        val old = cached("WBADT43452G296706", decodedAt = "2026-12-01T10:00:00Z")
        val newer = cached("WBADT43452G296706", decodedAt = "2026-12-05T10:00:00Z")
            .copy(model = "320d")

        val plan = BackupMerger.plan(
            StoredBackupData(emptyList(), emptyList(), listOf(old), emptyList()),
            bundle(cache = listOf(newer)),
        )

        assertEquals("320d", plan.vinRecordsToUpsert.single().model)
        assertEquals(1, plan.report.vinRecordsUpdated)
        assertEquals(0, plan.report.vinRecordsAdded)
    }

    @Test
    fun `an older VIN answer is skipped`() {
        val stored = cached("WBADT43452G296706", decodedAt = "2026-12-05T10:00:00Z")
        val older = cached("WBADT43452G296706", decodedAt = "2026-12-01T10:00:00Z")

        val plan = BackupMerger.plan(
            StoredBackupData(emptyList(), emptyList(), listOf(stored), emptyList()),
            bundle(cache = listOf(older)),
        )

        assertTrue(plan.vinRecordsToUpsert.isEmpty())
        assertEquals(1, plan.report.skipped)
    }

    @Test
    fun `the second import of the same file changes nothing`() {
        val customer = customer("Autohaus Nord", updated = "2026-12-01T10:00:00Z")
        val vehicle = vehicle(owner = customer.id, updated = "2026-12-01T10:00:00Z")
        val spec = wheelSpec()
        val cache = cached("WBADT43452G296706", decodedAt = "2026-12-01T10:00:00Z")
        val bundle = BackupBundle(
            writtenAt,
            listOf(customer),
            listOf(vehicle),
            listOf(cache),
            listOf(spec),
        )

        val applied = apply(empty, BackupMerger.plan(empty, bundle))
        val second = BackupMerger.plan(applied, bundle)

        assertTrue(!second.report.hasChanges)
        assertTrue(second.customersToInsert.isEmpty())
        assertTrue(second.vehiclesToInsert.isEmpty())
        assertTrue(second.wheelValuesToInsert.isEmpty())
    }

    private fun bundle(
        customers: List<Customer> = emptyList(),
        vehicles: List<Vehicle> = emptyList(),
        cache: List<VehicleData> = emptyList(),
        specs: List<WheelSpec> = emptyList(),
    ) = BackupBundle(writtenAt, customers, vehicles, cache, specs)

    private fun stored(vararg customers: Customer) =
        StoredBackupData(customers.toList(), emptyList(), emptyList(), emptyList())

    private fun customer(
        name: String,
        createdAt: String = "2026-11-01T10:00:00Z",
        updated: String = "2026-12-01T10:00:00Z",
        id: UUID = UUID.randomUUID(),
    ) = Customer(
        id = CustomerId(id),
        displayName = name,
        notes = null,
        createdAt = Instant.parse(createdAt),
        updatedAt = Instant.parse(updated),
    )

    private fun vehicle(
        owner: CustomerId? = null,
        vin: String = "WBADT43452G296706",
        description: String = "BMW 320d",
        updated: String = "2026-12-01T10:00:00Z",
        id: UUID = UUID.randomUUID(),
    ) = Vehicle(
        id = VehicleId(id),
        customerId = owner,
        description = description,
        registrationPlate = null,
        vin = (Vin.parse(vin) as VinParseResult.Valid).vin,
        createdAt = Instant.parse("2026-11-01T10:00:00Z"),
        updatedAt = Instant.parse(updated),
    )

    private fun wheelSpec(
        make: String = "BMW",
        model: String = "320d",
        id: UUID = UUID.randomUUID(),
    ) = WheelSpec(
        id = WheelSpecId(id),
        make = make,
        model = model,
        modelYear = 2019,
        bodyType = BodyType.SALOON,
        fuelType = FuelType.DIESEL,
        tyreSize = "225/45 R17",
        boltCount = 5,
        boltTorqueNm = 130,
        pressureFrontKpa = 220,
        pressureRearKpa = 240,
        sourceNote = "Door-frame label",
        sourceUrl = null,
        enteredAt = Instant.parse("2026-12-01T10:00:00Z"),
    )

    private fun cached(
        vin: String,
        decodedAt: String = "2026-12-01T10:00:00Z",
    ) = VehicleData(
        vin = (Vin.parse(vin) as VinParseResult.Valid).vin,
        make = "BMW",
        model = "525i",
        modelYear = 2002,
        vehicleType = "PASSENGER CAR",
        series = "5-Series",
        plantCountry = "GERMANY",
        wmiManufacturer = "BAYERISCHE MOTOREN WERKE AG",
        wmiCountry = "GERMANY",
        decodedOnline = true,
        decodedAt = Instant.parse(decodedAt),
    )

    private fun apply(stored: StoredBackupData, plan: MergePlan): StoredBackupData {
        val customers = stored.customers.toMutableList()
        plan.customersToInsert.forEach { customers += it }
        plan.customersToUpdate.forEach { incoming ->
            val index = customers.indexOfFirst { it.id == incoming.id }
            customers[index] = incoming
        }

        val vehicles = stored.vehicles.toMutableList()
        plan.vehiclesToInsert.forEach { vehicles += it }
        plan.vehiclesToUpdate.forEach { incoming ->
            val index = vehicles.indexOfFirst { it.id == incoming.id }
            vehicles[index] = incoming
        }

        val cache = stored.vinCache.associateBy { it.vin.value }.toMutableMap()
        plan.vinRecordsToUpsert.forEach { cache[it.vin.value] = it }

        val specs = stored.wheelSpecs.toMutableList()
        plan.wheelValuesToInsert.forEach { specs += it }

        return StoredBackupData(customers, vehicles, cache.values.toList(), specs)
    }
}
