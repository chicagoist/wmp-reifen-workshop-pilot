package io.github.chicagoist.wmp.ui.customers

import io.github.chicagoist.wmp.domain.model.Customer
import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.repository.CustomerRepository
import io.github.chicagoist.wmp.domain.validation.CustomerCreation
import io.github.chicagoist.wmp.domain.validation.CustomerDraft
import io.github.chicagoist.wmp.domain.validation.CustomerValidator
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CustomersViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeCustomerRepository()
    private val fixedNow = Instant.parse("2026-12-12T10:00:00Z")

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = CustomersViewModel(repository) { fixedNow }

    @Test
    fun `state exposes the customers the repository emits`() = runTest(dispatcher) {
        repository.customers.value = listOf(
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
        assertEquals(1, repository.attempts)
        assertTrue(viewModel.state.value.customers.isEmpty())
    }

    @Test
    fun `a valid name is trimmed, created and the input cleared`() = runTest(dispatcher) {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onNameChange("  Werkstatt Müller ")
        viewModel.createCustomer()
        advanceUntilIdle()

        assertEquals(1, repository.attempts)
        assertEquals("Werkstatt Müller", repository.customers.value.single().displayName)
        assertEquals(fixedNow, repository.customers.value.single().createdAt)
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

    private fun customer(name: String) = Customer(
        id = CustomerId.random(),
        displayName = name,
        notes = null,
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
}
