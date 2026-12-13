package io.github.chicagoist.wmp.ui.customers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.chicagoist.wmp.domain.model.Customer
import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.model.Vehicle
import io.github.chicagoist.wmp.domain.model.VehicleId
import io.github.chicagoist.wmp.domain.repository.CustomerRepository
import io.github.chicagoist.wmp.domain.repository.VehicleDataRepository
import io.github.chicagoist.wmp.domain.repository.VehicleRepository
import io.github.chicagoist.wmp.domain.validation.CustomerCreation
import io.github.chicagoist.wmp.domain.validation.CustomerDraft
import io.github.chicagoist.wmp.domain.validation.VehicleCreation
import io.github.chicagoist.wmp.domain.validation.VehicleDraft
import io.github.chicagoist.wmp.domain.validation.VehicleField
import io.github.chicagoist.wmp.domain.validation.VehicleValidationError
import io.github.chicagoist.wmp.domain.vin.Vin
import io.github.chicagoist.wmp.domain.vin.VinLookupOutcome
import io.github.chicagoist.wmp.domain.vin.WheelSpec
import io.github.chicagoist.wmp.ui.vin.describeVin
import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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
    val vehicleVin: String = "",
    val vehicleDescriptionRequired: Boolean = false,
    val vehicleVinError: String? = null,
    /** Why no vehicle data could be added, or `null`. */
    val vehicleNotice: String? = null,
    /** The stored wheel values of the shown vehicles, by vehicle. */
    val vehicleSpecs: Map<VehicleId, WheelSpec> = emptyMap(),
)

/**
 * Presentation state for the customer screen, including the optional vehicles
 * of the selected customer and the wheel values stored for their VINs.
 *
 * The view model does not validate anything: it sends drafts to the repositories,
 * which own the rules, and renders whatever comes back. Duplicating a rule here
 * would let the two copies drift apart.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CustomersViewModel(
    private val customerRepository: CustomerRepository,
    private val vehicleRepository: VehicleRepository,
    private val vehicleDataRepository: VehicleDataRepository,
    private val now: () -> Instant = Instant::now,
) : ViewModel() {

    private val nameInput = MutableStateFlow("")
    private val nameRequired = MutableStateFlow(false)

    private val selectedCustomerId = MutableStateFlow<CustomerId?>(null)
    private val vehicleDescription = MutableStateFlow("")
    private val vehiclePlate = MutableStateFlow("")
    private val vehicleVin = MutableStateFlow("")
    private val vehicleDescriptionRequired = MutableStateFlow(false)
    private val vehicleVinError = MutableStateFlow<String?>(null)
    private val vehicleNotice = MutableStateFlow<String?>(null)

    private val vehiclesOfSelection = selectedCustomerId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else vehicleRepository.observeVehiclesOf(id)
    }

    private val specsOfSelection = vehiclesOfSelection
        .map { vehicles -> vehicles.mapNotNull { vehicle -> vehicle.vin?.value } }
        .distinctUntilChanged()
        .flatMapLatest { vins ->
            if (vins.isEmpty()) flowOf(emptyMap()) else vehicleDataRepository.observeWheelSpecs(vins)
        }

    private val nameFields = combine(nameInput, nameRequired) { name, required ->
        NameFields(name, required)
    }

    private val vehicleFields = combine(
        vehicleDescription,
        vehiclePlate,
        vehicleDescriptionRequired,
        vehicleVin,
        vehicleVinError,
    ) { description, plate, descriptionRequired, vin, vinError ->
        VehicleFields(description, plate, descriptionRequired, vin, vinError)
    }

    private val panel = combine(
        selectedCustomerId,
        vehiclesOfSelection,
        vehicleFields,
        vehicleNotice,
        specsOfSelection,
    ) { selectedId, vehicles, fields, notice, specs ->
        Panel(selectedId, vehicles, fields, notice, specs)
    }

    val state: StateFlow<CustomersUiState> = combine(
        customerRepository.observeCustomers(),
        nameFields,
        panel,
    ) { customers, name, panel ->
        CustomersUiState(
            customers = customers,
            nameInput = name.value,
            nameRequired = name.required,
            selectedCustomerId = panel.selectedId,
            selectedCustomerName = customers.firstOrNull { it.id == panel.selectedId }?.displayName,
            vehicles = panel.vehicles,
            vehicleDescription = panel.fields.description,
            vehiclePlate = panel.fields.plate,
            vehicleVin = panel.fields.vin,
            vehicleDescriptionRequired = panel.fields.descriptionRequired,
            vehicleVinError = panel.fields.vinError,
            vehicleNotice = panel.notice,
            vehicleSpecs = panel.vehicles.mapNotNull { vehicle ->
                val vin = vehicle.vin?.value ?: return@mapNotNull null
                panel.specs[vin]?.let { spec -> vehicle.id to spec }
            }.toMap(),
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
        clearVehicleInput()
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

    fun onVehicleVinChange(value: String) {
        vehicleVin.value = value.uppercase()
            .filter { character -> character in '0'..'9' || character in 'A'..'Z' }
            .take(Vin.LENGTH)
        vehicleVinError.value = null
    }

    /**
     * Creates a vehicle for the selected customer. The customer is optional in
     * the domain, but this panel only ever creates a linked one — the screen
     * describes provenance, not ownership.
     *
     * A VIN is optional as well. When one is given, the app also asks for the
     * vehicle data, so the customer row can show the wheel values stored for
     * that model. A failure there is reported, never hidden.
     */
    fun createVehicle() {
        val customerId = selectedCustomerId.value ?: return
        val draft = VehicleDraft(
            customerId = customerId,
            description = vehicleDescription.value,
            registrationPlate = vehiclePlate.value,
            vin = vehicleVin.value,
        )
        viewModelScope.launch {
            when (val result = vehicleRepository.create(draft, now())) {
                is VehicleCreation.Created -> {
                    clearVehicleInput()
                    vehicleNotice.value = null
                    result.vehicle.vin?.let { vin -> addVehicleData(vin.value) }
                }

                is VehicleCreation.Rejected -> {
                    vehicleDescriptionRequired.value =
                        result.errors.any { error -> error.field == VehicleField.DESCRIPTION }
                    vehicleVinError.value = result.errors
                        .filterIsInstance<VehicleValidationError.InvalidVin>()
                        .firstOrNull()
                        ?.let { error -> describeVin(error.errors) }
                }
            }
        }
    }

    private suspend fun addVehicleData(vin: String) {
        vehicleNotice.value = when (val outcome = vehicleDataRepository.lookup(vin, now())) {
            is VinLookupOutcome.Resolved -> outcome.problem
            is VinLookupOutcome.Unresolved -> "No vehicle data for this VIN. ${outcome.reason}"
            is VinLookupOutcome.InvalidVin -> describeVin(outcome.errors)
        }
    }

    private fun clearVehicleInput() {
        vehicleDescription.value = ""
        vehiclePlate.value = ""
        vehicleVin.value = ""
        vehicleDescriptionRequired.value = false
        vehicleVinError.value = null
        vehicleNotice.value = null
    }

    private data class NameFields(val value: String, val required: Boolean)

    private data class VehicleFields(
        val description: String,
        val plate: String,
        val descriptionRequired: Boolean,
        val vin: String,
        val vinError: String?,
    )

    private data class Panel(
        val selectedId: CustomerId?,
        val vehicles: List<Vehicle>,
        val fields: VehicleFields,
        val notice: String?,
        val specs: Map<String, WheelSpec>,
    )
}
