package io.github.chicagoist.wmp.domain.repository

import io.github.chicagoist.wmp.domain.model.Customer
import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.validation.CustomerCreation
import io.github.chicagoist.wmp.domain.validation.CustomerDraft
import io.github.chicagoist.wmp.domain.validation.CustomerUpdate
import java.time.Instant
import kotlinx.coroutines.flow.Flow

/**
 * Domain-owned contract for customer persistence.
 *
 * The contract speaks only in domain types; Room, SQL and Android stay in the
 * data layer. `now` is passed in so time is explicit and testable.
 */
interface CustomerRepository {
    fun observeCustomers(): Flow<List<Customer>>

    suspend fun customerById(id: CustomerId): Customer?

    suspend fun create(draft: CustomerDraft, now: Instant): CustomerCreation

    /** Changes the name and notes of a stored customer. The creation time is kept. */
    suspend fun update(id: CustomerId, draft: CustomerDraft, now: Instant): CustomerUpdate

    /**
     * Removes a customer. Its vehicles stay, without an owner: the link is
     * historical provenance, and the foreign key is set to null.
     */
    suspend fun delete(id: CustomerId): Boolean
}
