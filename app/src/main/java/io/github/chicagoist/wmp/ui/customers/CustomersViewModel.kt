package io.github.chicagoist.wmp.ui.customers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.chicagoist.wmp.domain.model.Customer
import io.github.chicagoist.wmp.domain.repository.CustomerRepository
import io.github.chicagoist.wmp.domain.validation.CustomerCreation
import io.github.chicagoist.wmp.domain.validation.CustomerDraft
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the screen shows. It holds no domain rules of its own. */
data class CustomersUiState(
    val customers: List<Customer> = emptyList(),
    val nameInput: String = "",
    val nameRequired: Boolean = false,
)

/**
 * Presentation state for the customer screen.
 *
 * The view model does not validate the name: it sends the draft to the
 * repository, which owns the rule, and renders whatever comes back. Duplicating
 * the rule here would let the two copies drift apart.
 */
class CustomersViewModel(
    private val repository: CustomerRepository,
    private val now: () -> Instant = Instant::now,
) : ViewModel() {

    private val nameInput = MutableStateFlow("")
    private val nameRequired = MutableStateFlow(false)

    val state: StateFlow<CustomersUiState> =
        combine(repository.observeCustomers(), nameInput, nameRequired) { customers, name, required ->
            CustomersUiState(customers = customers, nameInput = name, nameRequired = required)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = CustomersUiState(),
        )

    fun onNameChange(value: String) {
        nameInput.value = value
        if (value.isNotBlank()) {
            nameRequired.value = false
        }
    }

    fun createCustomer() {
        val draft = CustomerDraft(displayName = nameInput.value)
        viewModelScope.launch {
            when (repository.create(draft, now())) {
                is CustomerCreation.Created -> {
                    nameInput.value = ""
                    nameRequired.value = false
                }

                is CustomerCreation.Rejected -> nameRequired.value = true
            }
        }
    }
}
