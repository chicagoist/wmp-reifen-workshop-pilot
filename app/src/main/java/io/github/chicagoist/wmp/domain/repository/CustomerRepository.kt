package io.github.chicagoist.wmp.domain.repository

import io.github.chicagoist.wmp.domain.model.Customer
import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.validation.CustomerCreation
import io.github.chicagoist.wmp.domain.validation.CustomerDraft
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
}
