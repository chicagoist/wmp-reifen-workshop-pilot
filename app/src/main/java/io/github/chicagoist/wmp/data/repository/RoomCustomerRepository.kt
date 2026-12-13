package io.github.chicagoist.wmp.data.repository

import io.github.chicagoist.wmp.data.local.CustomerDao
import io.github.chicagoist.wmp.data.mapping.toDomain
import io.github.chicagoist.wmp.data.mapping.toEntity
import io.github.chicagoist.wmp.domain.model.Customer
import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.repository.CustomerRepository
import io.github.chicagoist.wmp.domain.validation.CustomerCreation
import io.github.chicagoist.wmp.domain.validation.CustomerDraft
import io.github.chicagoist.wmp.domain.validation.CustomerUpdate
import io.github.chicagoist.wmp.domain.validation.CustomerValidator
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Room-backed customer repository.
 *
 * Validation happens here, before anything is written: a rejected draft never
 * reaches SQLite. The class stays free of Android types other than the DAO
 * contract, so it is testable on the JVM with a fake DAO.
 */
class RoomCustomerRepository(
    private val dao: CustomerDao,
) : CustomerRepository {

    override fun observeCustomers(): Flow<List<Customer>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun customerById(id: CustomerId): Customer? =
        dao.findById(id.value.toString())?.toDomain()

    override suspend fun create(draft: CustomerDraft, now: Instant): CustomerCreation {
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
        dao.insert(customer.toEntity())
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

        val stored = dao.findById(id.value.toString())?.toDomain()
            ?: return CustomerUpdate.NotFound
        val normalized = CustomerValidator.normalize(draft)
        val customer = stored.copy(
            displayName = normalized.displayName,
            notes = normalized.notes,
            updatedAt = now,
        )
        dao.update(customer.toEntity())
        return CustomerUpdate.Updated(customer)
    }

    override suspend fun delete(id: CustomerId): Boolean =
        dao.deleteById(id.value.toString()) > 0
}
