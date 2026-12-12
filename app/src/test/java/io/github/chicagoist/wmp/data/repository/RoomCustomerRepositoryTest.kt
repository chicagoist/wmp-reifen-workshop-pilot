package io.github.chicagoist.wmp.data.repository

import io.github.chicagoist.wmp.data.local.CustomerDao
import io.github.chicagoist.wmp.data.local.CustomerEntity
import io.github.chicagoist.wmp.domain.validation.CustomerCreation
import io.github.chicagoist.wmp.domain.validation.CustomerDraft
import io.github.chicagoist.wmp.domain.validation.CustomerField
import io.github.chicagoist.wmp.domain.validation.CustomerValidationError
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomCustomerRepositoryTest {

    private val now = Instant.parse("2026-12-12T12:00:00Z")

    @Test
    fun `an invalid draft is rejected and never written`() = runBlocking {
        val dao = FakeCustomerDao()
        val repository = RoomCustomerRepository(dao)

        val result = repository.create(CustomerDraft(displayName = "  "), now)

        assertTrue(result is CustomerCreation.Rejected)
        assertEquals(
            listOf(CustomerValidationError.Required(CustomerField.DISPLAY_NAME)),
            (result as CustomerCreation.Rejected).errors,
        )
        assertTrue(dao.rows.isEmpty())
    }

    @Test
    fun `a valid draft is normalized, stored and returned`() = runBlocking {
        val dao = FakeCustomerDao()
        val repository = RoomCustomerRepository(dao)

        val result = repository.create(
            CustomerDraft(displayName = "  Autohaus Nord ", notes = "   "),
            now,
        )

        assertTrue(result is CustomerCreation.Created)
        val customer = (result as CustomerCreation.Created).customer
        assertEquals("Autohaus Nord", customer.displayName)
        assertNull(customer.notes)
        assertEquals(now, customer.createdAt)
        assertEquals(now, customer.updatedAt)
        assertEquals(1, dao.rows.size)
        assertEquals(customer.id.value.toString(), dao.rows.single().id)
    }

    @Test
    fun `stored customers are observable in domain form`() = runBlocking {
        val dao = FakeCustomerDao()
        val repository = RoomCustomerRepository(dao)
        repository.create(CustomerDraft(displayName = "Autohaus Nord"), now)

        val customers = repository.observeCustomers().first()

        assertEquals(1, customers.size)
        assertEquals("Autohaus Nord", customers.single().displayName)
        assertEquals(repository.customerById(customers.single().id), customers.single())
    }

    @Test
    fun `an unknown identifier returns null`() = runBlocking {
        val repository = RoomCustomerRepository(FakeCustomerDao())

        assertNull(repository.customerById(io.github.chicagoist.wmp.domain.model.CustomerId.random()))
    }

    private class FakeCustomerDao : CustomerDao {
        val rows = mutableListOf<CustomerEntity>()
        private val state = MutableStateFlow<List<CustomerEntity>>(emptyList())

        override fun observeAll(): Flow<List<CustomerEntity>> = state

        override suspend fun findById(id: String): CustomerEntity? = rows.firstOrNull { it.id == id }

        override suspend fun insert(entity: CustomerEntity) {
            rows += entity
            state.value = rows.toList()
        }

        override suspend fun update(entity: CustomerEntity) {
            val index = rows.indexOfFirst { it.id == entity.id }
            if (index >= 0) {
                rows[index] = entity
                state.value = rows.toList()
            }
        }
    }
}
