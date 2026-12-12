package io.github.chicagoist.wmp.ui.customers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.chicagoist.wmp.domain.model.Customer
import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.model.Vehicle
import io.github.chicagoist.wmp.domain.repository.CustomerRepository
import io.github.chicagoist.wmp.domain.repository.VehicleRepository
import io.github.chicagoist.wmp.domain.validation.CustomerCreation
import io.github.chicagoist.wmp.domain.validation.CustomerDraft
import io.github.chicagoist.wmp.domain.validation.VehicleCreation
import io.github.chicagoist.wmp.domain.validation.VehicleDraft
import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the screen shows. It holds no domain rules of its own. */
data class CustomersUiState(
    val customers: List<Customer> = emptyList(),
    val nameInput: String = "",
    val nameRequired: Boolean = false,
    val selectedCustomerId: CustomerId? = null,
    val selectedCustomerName: String? = null,
    val vehicles: List<Vehicle> = emptyList(),
    val vehicleDescription: String = "",
    val vehiclePlate: String = "",
    val vehicleDescriptionRequired: Boolean = false,
)

/**
 * Presentation state for the customer screen, including the optional vehicles
 * of the selected customer.
 *
 * The view model does not validate anything: it sends drafts to the repositories,
 * which own the rules, and renders whatever comes back. Duplicating a rule here
 * would let the two copies drift apart.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CustomersViewModel(
    private val customerRepository: CustomerRepository,
    private val vehicleRepository: VehicleRepository,
    private val now: () -> Instant = Instant::now,
) : ViewModel() {

    private val nameInput = MutableStateFlow("")
    private val nameRequired = MutableStateFlow(false)

    private val selectedCustomerId = MutableStateFlow<CustomerId?>(null)
    private val vehicleDescription = MutableStateFlow("")
    private val vehiclePlate = MutableStateFlow("")
    private val vehicleDescriptionRequired = MutableStateFlow(false)

    private val vehiclesOfSelection = selectedCustomerId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else vehicleRepository.observeVehiclesOf(id)
    }

    private val inputs = combine(
        nameInput,
        nameRequired,
        vehicleDescription,
        vehiclePlate,
        vehicleDescriptionRequired,
    ) { name, nameRequired, description, plate, descriptionRequired ->
        Inputs(name, nameRequired, description, plate, descriptionRequired)
    }

    val state: StateFlow<CustomersUiState> = combine(
        customerRepository.observeCustomers(),
        inputs,
        selectedCustomerId,
        vehiclesOfSelection,
    ) { customers, inputs, selectedId, vehicles ->
        CustomersUiState(
            customers = customers,
            nameInput = inputs.name,
            nameRequired = inputs.nameRequired,
            selectedCustomerId = selectedId,
            selectedCustomerName = customers.firstOrNull { it.id == selectedId }?.displayName,
            vehicles = vehicles,
            vehicleDescription = inputs.vehicleDescription,
            vehiclePlate = inputs.vehiclePlate,
            vehicleDescriptionRequired = inputs.vehicleDescriptionRequired,
        )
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
            when (customerRepository.create(draft, now())) {
                is CustomerCreation.Created -> {
                    nameInput.value = ""
                    nameRequired.value = false
                }

                is CustomerCreation.Rejected -> nameRequired.value = true
            }
        }
    }

    /** Selects a customer for the vehicle panel; selecting the same one closes it. */
    fun selectCustomer(id: CustomerId) {
        selectedCustomerId.value = if (selectedCustomerId.value == id) null else id
        vehicleDescription.value = ""
        vehiclePlate.value = ""
        vehicleDescriptionRequired.value = false
    }

    fun onVehicleDescriptionChange(value: String) {
        vehicleDescription.value = value
        if (value.isNotBlank()) {
            vehicleDescriptionRequired.value = false
        }
    }

    fun onVehiclePlateChange(value: String) {
        vehiclePlate.value = value
    }

    /**
     * Creates a vehicle for the selected customer. The customer is optional in
     * the domain, but this panel only ever creates a linked one — the screen
     * describes provenance, not ownership.
     */
    fun createVehicle() {
        val customerId = selectedCustomerId.value ?: return
        val draft = VehicleDraft(
            customerId = customerId,
            description = vehicleDescription.value,
            registrationPlate = vehiclePlate.value,
        )
        viewModelScope.launch {
            when (vehicleRepository.create(draft, now())) {
                is VehicleCreation.Created -> {
                    vehicleDescription.value = ""
                    vehiclePlate.value = ""
                    vehicleDescriptionRequired.value = false
                }

                is VehicleCreation.Rejected -> vehicleDescriptionRequired.value = true
            }
        }
    }

    private data class Inputs(
        val name: String,
        val nameRequired: Boolean,
        val vehicleDescription: String,
        val vehiclePlate: String,
        val vehicleDescriptionRequired: Boolean,
    )
}
