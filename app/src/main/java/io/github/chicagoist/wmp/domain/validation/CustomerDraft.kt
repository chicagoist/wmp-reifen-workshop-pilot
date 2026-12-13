package io.github.chicagoist.wmp.domain.validation

import io.github.chicagoist.wmp.domain.model.Customer

/** Input needed to create a customer. The identifier and timestamps are assigned by the repository. */
data class CustomerDraft(
    val displayName: String,
    val notes: String? = null,
)

enum class CustomerField {
    DISPLAY_NAME,
}

/** A validation problem, kept separate from any UI or persistence concern. */
sealed interface CustomerValidationError {
    val field: CustomerField

    data class Required(override val field: CustomerField) : CustomerValidationError
}

/**
 * The only customer rule the pilot baseline can justify from its own documents:
 * a customer must be addressable by a non-blank display name.
 */
object CustomerValidator {

    fun validate(draft: CustomerDraft): List<CustomerValidationError> = buildList {
        if (draft.displayName.isBlank()) {
            add(CustomerValidationError.Required(CustomerField.DISPLAY_NAME))
        }
    }

    /** Trims user input and collapses blank optional text to `null`. */
    fun normalize(draft: CustomerDraft): CustomerDraft = draft.copy(
        displayName = draft.displayName.trim(),
        notes = draft.notes?.trim()?.takeUnless { it.isEmpty() },
    )
}

/** Outcome of a create request. Invalid input is reported, never silently stored. */
sealed interface CustomerCreation {
    data class Created(val customer: Customer) : CustomerCreation
    data class Rejected(val errors: List<CustomerValidationError>) : CustomerCreation
}

/** Outcome of a change to a stored customer. The identifier and creation time stay unchanged. */
sealed interface CustomerUpdate {
    data class Updated(val customer: Customer) : CustomerUpdate
    data class Rejected(val errors: List<CustomerValidationError>) : CustomerUpdate
    object NotFound : CustomerUpdate
}
