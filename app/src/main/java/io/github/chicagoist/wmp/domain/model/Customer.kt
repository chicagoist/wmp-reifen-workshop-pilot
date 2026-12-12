package io.github.chicagoist.wmp.domain.model

import java.time.Instant

/**
 * A customer of the workshop: the owner of active stored inventory.
 *
 * Timestamps are UTC instants; local presentation happens only at the UI
 * boundary. Only [displayName] is required by the pilot baseline — no address,
 * tax or identity rules are invented here, because no verified rule source
 * exists yet.
 */
data class Customer(
    val id: CustomerId,
    val displayName: String,
    val notes: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)
