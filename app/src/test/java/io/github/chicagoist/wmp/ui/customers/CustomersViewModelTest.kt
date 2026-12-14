package io.github.chicagoist.wmp.ui.customers

import io.github.chicagoist.wmp.domain.model.Customer
import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.model.Vehicle
import io.github.chicagoist.wmp.domain.model.VehicleId
import io.github.chicagoist.wmp.domain.repository.CustomerRepository
import io.github.chicagoist.wmp.R
import io.github.chicagoist.wmp.domain.repository.VehicleDataRepository
import io.github.chicagoist.wmp.domain.repository.VehicleRepository
import io.github.chicagoist.wmp.domain.validation.CustomerCreation
import io.github.chicagoist.wmp.domain.validation.CustomerDraft
import io.github.chicagoist.wmp.domain.validation.CustomerUpdate
import io.github.chicagoist.wmp.domain.validation.CustomerValidator
import io.github.chicagoist.wmp.domain.validation.VehicleCreation
import io.github.chicagoist.wmp.domain.validation.VehicleDraft
import io.github.chicagoist.wmp.domain.validation.VehicleUpdate
import io.github.chicagoist.wmp.domain.validation.VehicleValidator
import io.github.chicagoist.wmp.domain.vin.VehicleData
import io.github.chicagoist.wmp.domain.vin.Vin
import io.github.chicagoist.wmp.domain.vin.VinLookupOutcome
import io.github.chicagoist.wmp.domain.vin.VinParseResult
import io.github.chicagoist.wmp.domain.vin.WheelSpec
import io.github.chicagoist.wmp.domain.vin.WheelSpecDraft
import io.github.chicagoist.wmp.domain.vin.WheelSpecId
import io.github.chicagoist.wmp.domain.vin.WheelSpecSaveResult
import io.github.chicagoist.wmp.ui.text.UiText
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CustomersViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val customerRepository = FakeCustomerRepository()
    private val vehicleRepository = FakeVehicleRepository()
    private val vehicleDataRepository = FakeVehicleDataRepository()
    private val fixedNow = Instant.parse("2026-12-12T10:00:00Z")

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = CustomersViewModel(
        customerRepository = customerRepository,
        vehicleRepository = vehicleRepository,
        vehicleDataRepository = vehicleDataRepository,
        now = { fixedNow },
    )

    // --- customers ---------------------------------------------------------

    @Test
    fun `state exposes the customers the repository emits`() = runTest(dispatcher) {
        customerRepository.customers.value = listOf(
            customer("Werkstatt Müller"),
            customer("Reifenservice Nord"),
        )

        val state = viewModel().state
        advanceUntilIdle()

        assertEquals(
            listOf("Werkstatt Müller", "Reifenservice Nord"),
            state.value.customers.map { it.displayName },
        )
    }

    @Test
    fun `a blank name is rejected and nothing is written`() = runTest(dispatcher) {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onNameChange("   ")
        viewModel.createCustomer()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.nameRequired)
        // The draft reached the repository, and the repository refused it.
        assertEquals(1, customerRepository.attempts)
        assertTrue(viewModel.state.value.customers.isEmpty())
    }

    @Test
    fun `a valid name is trimmed, created and the input cleared`() = runTest(dispatcher) {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onNameChange("  Werkstatt Müller ")
        viewModel.createCustomer()
        advanceUntilIdle()

        assertEquals(1, customerRepository.attempts)
        assertEquals("Werkstatt Müller", customerRepository.customers.value.single().displayName)
        assertEquals(fixedNow, customerRepository.customers.value.single().createdAt)
        assertEquals("", viewModel.state.value.nameInput)
        assertFalse(viewModel.state.value.nameRequired)
    }

    @Test
    fun `the required hint disappears as soon as the name is not blank`() = runTest(dispatcher) {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.createCustomer()
        advanceUntilIdle()
        assertTrue(viewModel.state.value.nameRequired)

        viewModel.onNameChange("W")
        advanceUntilIdle()

        assertFalse(viewModel.state.value.nameRequired)
    }

    // --- vehicles ----------------------------------------------------------

    @Test
    fun `selecting a customer observes only its vehicles`() = runTest(dispatcher) {
        val muller = customer("Werkstatt Müller")
        val nord = customer("Reifenservice Nord")
        customerRepository.customers.value = listOf(muller, nord)
        vehicleRepository.add(vehicle(nord.id, "Transporter"))
        vehicleRepository.add(vehicle(muller.id, "Kombi"))
        vehicleRepository.add(vehicle(muller.id, "Lieferwagen"))

        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.selectCustomer(muller.id)
        advanceUntilIdle()

        assertEquals(muller.id, viewModel.state.value.selectedCustomerId)
        assertEquals("Werkstatt Müller", viewModel.state.value.selectedCustomerName)
        assertEquals(
            listOf("Kombi", "Lieferwagen"),
            viewModel.state.value.vehicles.map { it.description },
        )
    }

    @Test
    fun `selecting the same customer again closes the vehicle panel`() = runTest(dispatcher) {
        val muller = customer("Werkstatt Müller")
        customerRepository.customers.value = listOf(muller)

        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.selectCustomer(muller.id)
        viewModel.selectCustomer(muller.id)
        advanceUntilIdle()

        assertNull(viewModel.state.value.selectedCustomerId)
        assertTrue(viewModel.state.value.vehicles.isEmpty())
    }

    @Test
    fun `a blank vehicle description is rejected and no vehicle is written`() = runTest(dispatcher) {
        val muller = customer("Werkstatt Müller")
        customerRepository.customers.value = listOf(muller)

        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.selectCustomer(muller.id)
        advanceUntilIdle()

        viewModel.onVehicleDescriptionChange("   ")
        viewModel.createVehicle()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.vehicleDescriptionRequired)
        assertEquals(1, vehicleRepository.attempts)
        assertTrue(vehicleRepository.all().isEmpty())
    }

    @Test
    fun `a vehicle is linked to the selected customer and the fields are cleared`() = runTest(dispatcher) {
        val muller = customer("Werkstatt Müller")
        customerRepository.customers.value = listOf(muller)

        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.selectCustomer(muller.id)
        advanceUntilIdle()

        viewModel.onVehicleDescriptionChange("  Kombi ")
        viewModel.onVehiclePlateChange("  M-AB 123 ")
        viewModel.createVehicle()
        advanceUntilIdle()

        val created = vehicleRepository.all().single()
        assertEquals(muller.id, created.customerId)
        assertEquals("Kombi", created.description)
        assertEquals("M-AB 123", created.registrationPlate)
        assertEquals(fixedNow, created.createdAt)
        assertEquals("", viewModel.state.value.vehicleDescription)
        assertEquals("", viewModel.state.value.vehiclePlate)
        assertEquals(listOf("Kombi"), viewModel.state.value.vehicles.map { it.description })
    }

    @Test
    fun `creating a vehicle without a selected customer does nothing`() = runTest(dispatcher) {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onVehicleDescriptionChange("Kombi")
        viewModel.createVehicle()
        advanceUntilIdle()

        assertEquals(0, vehicleRepository.attempts)
        assertTrue(vehicleRepository.all().isEmpty())
    }

    // --- vehicle data ------------------------------------------------------

    @Test
    fun `a vehicle with a vin stores it and asks for the vehicle data`() = runTest(dispatcher) {
        val muller = customer("Werkstatt Müller")
        customerRepository.customers.value = listOf(muller)

        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.selectCustomer(muller.id)
        advanceUntilIdle()

        viewModel.onVehicleDescriptionChange("Kombi")
        viewModel.onVehicleVinChange(" wbadT43452g296706 ")
        viewModel.createVehicle()
        advanceUntilIdle()

        assertEquals("WBADT43452G296706", vehicleRepository.all().single().vin?.value)
        assertEquals(listOf("WBADT43452G296706"), vehicleDataRepository.lookups)
        assertEquals("", viewModel.state.value.vehicleVin)
    }

    @Test
    fun `an invalid vin is reported and no vehicle is written`() = runTest(dispatcher) {
        val muller = customer("Werkstatt Müller")
        customerRepository.customers.value = listOf(muller)

        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.selectCustomer(muller.id)
        advanceUntilIdle()

        viewModel.onVehicleDescriptionChange("Kombi")
        viewModel.onVehicleVinChange("12345")
        viewModel.createVehicle()
        advanceUntilIdle()

        assertTrue(vehicleRepository.all().isEmpty())
        assertEquals(UiText.Res(R.string.vin_error_wrong_length), viewModel.state.value.vehicleVinError)
        assertTrue(vehicleDataRepository.lookups.isEmpty())
    }

    @Test
    fun `the stored values of a vehicle are exposed for its row`() = runTest(dispatcher) {
        val muller = customer("Werkstatt Müller")
        customerRepository.customers.value = listOf(muller)
        val kombi = vehicle(muller.id, "Kombi").copy(vin = vin("WBADT43452G296706"))
        vehicleRepository.add(kombi)
        vehicleDataRepository.specs.value = mapOf("WBADT43452G296706" to spec())

        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.selectCustomer(muller.id)
        advanceUntilIdle()

        val shown = viewModel.state.value.vehicleSpecs[kombi.id]
        assertEquals(130, shown?.boltTorqueNm)
        assertEquals(220, shown?.pressureFrontKpa)
        assertEquals(240, shown?.pressureRearKpa)
    }

    @Test
    fun `a vehicle without a vin shows no values`() = runTest(dispatcher) {
        val muller = customer("Werkstatt Müller")
        customerRepository.customers.value = listOf(muller)
        vehicleRepository.add(vehicle(muller.id, "Kombi"))

        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.selectCustomer(muller.id)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.vehicleSpecs.isEmpty())
    }

    @Test
    fun `a vehicle without a vin and without a plate is rejected`() = runTest(dispatcher) {
        val muller = customer("Werkstatt Müller")
        customerRepository.customers.value = listOf(muller)

        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.selectCustomer(muller.id)
        advanceUntilIdle()

        viewModel.onVehicleDescriptionChange("Kombi")
        viewModel.createVehicle()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.vehicleIdentifierRequired)
        assertTrue(vehicleRepository.all().isEmpty())
    }

    @Test
    fun `a plate alone is enough to create a vehicle`() = runTest(dispatcher) {
        val muller = customer("Werkstatt Müller")
        customerRepository.customers.value = listOf(muller)

        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.selectCustomer(muller.id)
        advanceUntilIdle()

        viewModel.onVehicleDescriptionChange("Kombi")
        viewModel.onVehiclePlateChange(" M-AB 123 ")
        viewModel.createVehicle()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.vehicleIdentifierRequired)
        assertEquals("M-AB 123", vehicleRepository.all().single().registrationPlate)
    }

    // --- changing and deleting ---------------------------------------------

    @Test
    fun `a customer name can be changed and the creation time stays`() = runTest(dispatcher) {
        val muller = customer("Werkstatt Müller")
        customerRepository.customers.value = listOf(muller)

        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onEditCustomer(muller)
        advanceUntilIdle()
        assertEquals(muller.id, viewModel.state.value.editingCustomerId)
        assertEquals("Werkstatt Müller", viewModel.state.value.nameInput)

        viewModel.onNameChange("Werkstatt Müller GmbH")
        viewModel.saveCustomer()
        advanceUntilIdle()

        val stored = customerRepository.customers.value.single()
        assertEquals(muller.id, stored.id)
        assertEquals("Werkstatt Müller GmbH", stored.displayName)
        assertEquals(fixedNow, stored.createdAt)
        assertNull(viewModel.state.value.editingCustomerId)
        assertEquals("", viewModel.state.value.nameInput)
    }

    @Test
    fun `changing a customer name to blank keeps the old name`() = runTest(dispatcher) {
        val muller = customer("Werkstatt Müller")
        customerRepository.customers.value = listOf(muller)

        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onEditCustomer(muller)
        viewModel.onNameChange("   ")
        viewModel.saveCustomer()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.nameRequired)
        assertEquals("Werkstatt Müller", customerRepository.customers.value.single().displayName)
    }

    @Test
    fun `cancelling a change leaves the customer untouched`() = runTest(dispatcher) {
        val muller = customer("Werkstatt Müller")
        customerRepository.customers.value = listOf(muller)

        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onEditCustomer(muller)
        viewModel.onNameChange("Something else")
        viewModel.cancelCustomerEdit()
        advanceUntilIdle()

        assertNull(viewModel.state.value.editingCustomerId)
        assertEquals("", viewModel.state.value.nameInput)
        assertEquals("Werkstatt Müller", customerRepository.customers.value.single().displayName)
    }

    @Test
    fun `a deleted customer closes its vehicle panel`() = runTest(dispatcher) {
        val muller = customer("Werkstatt Müller")
        customerRepository.customers.value = listOf(muller)
        vehicleRepository.add(vehicle(muller.id, "Kombi"))

        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.selectCustomer(muller.id)
        advanceUntilIdle()

        viewModel.deleteCustomer(muller.id)
        advanceUntilIdle()

        assertTrue(customerRepository.customers.value.isEmpty())
        assertNull(viewModel.state.value.selectedCustomerId)
        assertTrue(viewModel.state.value.vehicles.isEmpty())
    }

    @Test
    fun `a vehicle can be changed and keeps its creation time`() = runTest(dispatcher) {
        val muller = customer("Werkstatt Müller")
        customerRepository.customers.value = listOf(muller)
        val kombi = vehicle(muller.id, "Kombi").copy(registrationPlate = "M-AB 123")
        vehicleRepository.add(kombi)

        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.selectCustomer(muller.id)
        advanceUntilIdle()

        viewModel.onEditVehicle(kombi)
        advanceUntilIdle()
        assertEquals(kombi.id, viewModel.state.value.editingVehicleId)
        assertEquals("M-AB 123", viewModel.state.value.vehiclePlate)

        viewModel.onVehicleDescriptionChange("Kombi, blue")
        viewModel.onVehiclePlateChange("M-AB 9999")
        viewModel.saveVehicle()
        advanceUntilIdle()

        val stored = vehicleRepository.all().single()
        assertEquals(kombi.id, stored.id)
        assertEquals("Kombi, blue", stored.description)
        assertEquals("M-AB 9999", stored.registrationPlate)
        assertEquals(kombi.createdAt, stored.createdAt)
        assertNull(viewModel.state.value.editingVehicleId)
        assertEquals(listOf("Kombi, blue"), viewModel.state.value.vehicles.map { it.description })
    }

    @Test
    fun `cancelling a vehicle change leaves the vehicle untouched`() = runTest(dispatcher) {
        val muller = customer("Werkstatt Müller")
        customerRepository.customers.value = listOf(muller)
        val kombi = vehicle(muller.id, "Kombi").copy(registrationPlate = "M-AB 123")
        vehicleRepository.add(kombi)

        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.selectCustomer(muller.id)
        advanceUntilIdle()
        viewModel.onEditVehicle(kombi)
        viewModel.onVehicleDescriptionChange("Something else")
        viewModel.cancelVehicleEdit()
        advanceUntilIdle()

        assertNull(viewModel.state.value.editingVehicleId)
        assertEquals("", viewModel.state.value.vehicleDescription)
        assertEquals("Kombi", vehicleRepository.all().single().description)
    }

    @Test
    fun `a vehicle can be deleted`() = runTest(dispatcher) {
        val muller = customer("Werkstatt Müller")
        customerRepository.customers.value = listOf(muller)
        val kombi = vehicle(muller.id, "Kombi").copy(registrationPlate = "M-AB 123")
        vehicleRepository.add(kombi)

        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.selectCustomer(muller.id)
        advanceUntilIdle()

        viewModel.deleteVehicle(kombi.id)
        advanceUntilIdle()

        assertTrue(vehicleRepository.all().isEmpty())
        assertTrue(viewModel.state.value.vehicles.isEmpty())
    }

    // --- fixtures ----------------------------------------------------------

    private fun customer(name: String) = Customer(
        id = CustomerId.random(),
        displayName = name,
        notes = null,
        createdAt = fixedNow,
        updatedAt = fixedNow,
    )

    private fun vehicle(customerId: CustomerId, description: String) = Vehicle(
        id = VehicleId.random(),
        customerId = customerId,
        description = description,
        registrationPlate = null,
        createdAt = fixedNow,
        updatedAt = fixedNow,
    )

    private fun vin(value: String): Vin = (Vin.parse(value) as VinParseResult.Valid).vin

    private fun spec() = WheelSpec(
        id = WheelSpecId.random(),
        make = "BMW",
        model = "525i",
        modelYear = 2002,
        bodyType = null,
        fuelType = null,
        tyreSize = null,
        boltCount = null,
        boltTorqueNm = 130,
        pressureFrontKpa = 220,
        pressureRearKpa = 240,
        sourceNote = "BMW owner's manual, checked by the workshop",
        sourceUrl = null,
        enteredAt = fixedNow,
    )

    /** An in-memory repository that keeps the real validation rule. */
    private class FakeCustomerRepository : CustomerRepository {

        val customers = MutableStateFlow<List<Customer>>(emptyList())
        var attempts = 0
            private set

        override fun observeCustomers(): Flow<List<Customer>> = customers

        override suspend fun customerById(id: CustomerId): Customer? =
            customers.value.firstOrNull { it.id == id }

        override suspend fun create(draft: CustomerDraft, now: Instant): CustomerCreation {
            attempts++
            val errors = CustomerValidator.validate(draft)
            if (errors.isNotEmpty()) {
                return CustomerCreation.Rejected(errors)
            }

            val normalized = CustomerValidator.normalize(draft)
            val customer = Customer(
                id = CustomerId.random(),
                displayName = normalized.displayName,
                notes = normalized.notes,
                createdAt = now,
                updatedAt = now,
            )
            customers.value = customers.value + customer
            return CustomerCreation.Created(customer)
        }

        override suspend fun update(
            id: CustomerId,
            draft: CustomerDraft,
            now: Instant,
        ): CustomerUpdate {
            val errors = CustomerValidator.validate(draft)
            if (errors.isNotEmpty()) {
                return CustomerUpdate.Rejected(errors)
            }

            val stored = customers.value.firstOrNull { it.id == id }
                ?: return CustomerUpdate.NotFound
            val normalized = CustomerValidator.normalize(draft)
            val updated = stored.copy(
                displayName = normalized.displayName,
                notes = normalized.notes,
                updatedAt = now,
            )
            customers.value = customers.value.map { customer ->
                if (customer.id == id) updated else customer
            }
            return CustomerUpdate.Updated(updated)
        }

        override suspend fun delete(id: CustomerId): Boolean {
            val before = customers.value.size
            customers.value = customers.value.filterNot { it.id == id }
            return customers.value.size != before
        }
    }

    /** An in-memory store of wheel values; no network call happens here. */
    private class FakeVehicleDataRepository : VehicleDataRepository {

        val specs = MutableStateFlow<Map<String, WheelSpec>>(emptyMap())
        val lookups = mutableListOf<String>()

        override suspend fun lookup(rawVin: String, now: Instant): VinLookupOutcome {
            lookups += rawVin
            val vin = (Vin.parse(rawVin) as VinParseResult.Valid).vin
            return VinLookupOutcome.Resolved(
                vehicle = VehicleData(
                    vin = vin,
                    make = "BMW",
                    model = "525i",
                    modelYear = 2002,
                    vehicleType = null,
                    series = null,
                    plantCountry = null,
                    wmiManufacturer = null,
                    wmiCountry = null,
                    decodedOnline = true,
                    decodedAt = now,
                ),
                spec = null,
                fromCache = false,
            )
        }

        override suspend fun saveWheelSpec(draft: WheelSpecDraft, now: Instant): WheelSpecSaveResult =
            WheelSpecSaveResult.Rejected(emptyList())

        override fun observeWheelSpecs(vins: List<String>): Flow<Map<String, WheelSpec>> =
            specs.map { all -> all.filterKeys { vin -> vin in vins } }
    }

    /** An in-memory vehicle store keyed by customer, keeping the real rule. */
    private class FakeVehicleRepository : VehicleRepository {

        private val byCustomer = MutableStateFlow<Map<CustomerId, List<Vehicle>>>(emptyMap())
        var attempts = 0
            private set

        fun add(vehicle: Vehicle) {
            val customerId = vehicle.customerId ?: return
            byCustomer.value = byCustomer.value +
                (customerId to (byCustomer.value[customerId].orEmpty() + vehicle))
        }

        fun all(): List<Vehicle> = byCustomer.value.values.flatten()

        override fun observeVehiclesOf(customerId: CustomerId): Flow<List<Vehicle>> =
            byCustomer.map { vehicles -> vehicles[customerId].orEmpty() }

        override suspend fun vehicleById(id: VehicleId): Vehicle? =
            all().firstOrNull { it.id == id }

        override suspend fun create(draft: VehicleDraft, now: Instant): VehicleCreation {
            attempts++
            val errors = VehicleValidator.validate(draft)
            if (errors.isNotEmpty()) {
                return VehicleCreation.Rejected(errors)
            }

            val normalized = VehicleValidator.normalize(draft)
            val vin = (normalized.vin?.let { Vin.parse(it) } as? VinParseResult.Valid)?.vin
            val vehicle = Vehicle(
                id = VehicleId.random(),
                customerId = normalized.customerId,
                description = normalized.description,
                registrationPlate = normalized.registrationPlate,
                vin = vin,
                createdAt = now,
                updatedAt = now,
            )
            normalized.customerId?.let { customerId ->
                byCustomer.value = byCustomer.value +
                    (customerId to (byCustomer.value[customerId].orEmpty() + vehicle))
            }
            return VehicleCreation.Created(vehicle)
        }

        override suspend fun update(
            id: VehicleId,
            draft: VehicleDraft,
            now: Instant,
        ): VehicleUpdate {
            val errors = VehicleValidator.validate(draft)
            if (errors.isNotEmpty()) {
                return VehicleUpdate.Rejected(errors)
            }

            val stored = all().firstOrNull { it.id == id } ?: return VehicleUpdate.NotFound
            val normalized = VehicleValidator.normalize(draft)
            val vin = (normalized.vin?.let { Vin.parse(it) } as? VinParseResult.Valid)?.vin
            val updated = stored.copy(
                description = normalized.description,
                registrationPlate = normalized.registrationPlate,
                vin = vin,
                updatedAt = now,
            )
            byCustomer.value = byCustomer.value.mapValues { (_, vehicles) ->
                vehicles.map { vehicle -> if (vehicle.id == id) updated else vehicle }
            }
            return VehicleUpdate.Updated(updated)
        }

        override suspend fun delete(id: VehicleId): Boolean {
            val present = all().any { it.id == id }
            byCustomer.value = byCustomer.value.mapValues { (_, vehicles) ->
                vehicles.filterNot { vehicle -> vehicle.id == id }
            }
            return present
        }
    }
}
