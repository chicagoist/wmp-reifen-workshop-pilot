package io.github.chicagoist.wmp.ui.customers

import io.github.chicagoist.wmp.domain.model.Customer
import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.model.Vehicle
import io.github.chicagoist.wmp.domain.model.VehicleId
import io.github.chicagoist.wmp.domain.repository.CustomerRepository
import io.github.chicagoist.wmp.domain.repository.VehicleRepository
import io.github.chicagoist.wmp.domain.validation.CustomerCreation
import io.github.chicagoist.wmp.domain.validation.CustomerDraft
import io.github.chicagoist.wmp.domain.validation.CustomerValidator
import io.github.chicagoist.wmp.domain.validation.VehicleCreation
import io.github.chicagoist.wmp.domain.validation.VehicleDraft
import io.github.chicagoist.wmp.domain.validation.VehicleValidator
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
    private val fixedNow = Instant.parse("2026-12-12T10:00:00Z")

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = CustomersViewModel(customerRepository, vehicleRepository) { fixedNow }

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
            val vehicle = Vehicle(
                id = VehicleId.random(),
                customerId = normalized.customerId,
                description = normalized.description,
                registrationPlate = normalized.registrationPlate,
                createdAt = now,
                updatedAt = now,
            )
            normalized.customerId?.let { customerId ->
                byCustomer.value = byCustomer.value +
                    (customerId to (byCustomer.value[customerId].orEmpty() + vehicle))
            }
            return VehicleCreation.Created(vehicle)
        }
    }
}
