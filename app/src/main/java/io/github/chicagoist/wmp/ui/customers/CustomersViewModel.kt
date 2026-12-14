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
import io.github.chicagoist.wmp.domain.validation.CustomerUpdate
import io.github.chicagoist.wmp.domain.validation.VehicleCreation
import io.github.chicagoist.wmp.domain.validation.VehicleDraft
import io.github.chicagoist.wmp.domain.validation.VehicleField
import io.github.chicagoist.wmp.domain.validation.VehicleUpdate
import io.github.chicagoist.wmp.domain.validation.VehicleValidationError
import io.github.chicagoist.wmp.domain.vin.Vin
import io.github.chicagoist.wmp.domain.vin.VinLookupOutcome
import io.github.chicagoist.wmp.domain.vin.WheelSpec
import io.github.chicagoist.wmp.R
import io.github.chicagoist.wmp.ui.text.UiText
import io.github.chicagoist.wmp.ui.text.res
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
    /** The customer whose name is being changed, or `null` when a new one is typed. */
    val editingCustomerId: CustomerId? = null,
    val customerNotice: UiText? = null,
    val selectedCustomerId: CustomerId? = null,
    val selectedCustomerName: String? = null,
    val vehicles: List<Vehicle> = emptyList(),
    val vehicleDescription: String = "",
    val vehiclePlate: String = "",
    val vehicleVin: String = "",
    val vehicleDescriptionRequired: Boolean = false,
    /** Neither a VIN nor a plate was given. */
    val vehicleIdentifierRequired: Boolean = false,
    val vehicleVinError: UiText? = null,
    /** The vehicle whose values are being changed, or `null` when a new one is typed. */
    val editingVehicleId: VehicleId? = null,
    /** Why no vehicle data could be added, or `null`. */
    val vehicleNotice: UiText? = null,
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
    private val editingCustomerId = MutableStateFlow<CustomerId?>(null)
    private val customerNotice = MutableStateFlow<UiText?>(null)

    private val selectedCustomerId = MutableStateFlow<CustomerId?>(null)
    private val editingVehicleId = MutableStateFlow<VehicleId?>(null)
    private val vehicleDescription = MutableStateFlow("")
    private val vehiclePlate = MutableStateFlow("")
    private val vehicleVin = MutableStateFlow("")
    private val vehicleDescriptionRequired = MutableStateFlow(false)
    private val vehicleIdentifierRequired = MutableStateFlow(false)
    private val vehicleVinError = MutableStateFlow<UiText?>(null)
    private val vehicleNotice = MutableStateFlow<UiText?>(null)

    private val vehiclesOfSelection = selectedCustomerId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else vehicleRepository.observeVehiclesOf(id)
    }

    private val specsOfSelection = vehiclesOfSelection
        .map { vehicles -> vehicles.mapNotNull { vehicle -> vehicle.vin?.value } }
        .distinctUntilChanged()
        .flatMapLatest { vins ->
            if (vins.isEmpty()) flowOf(emptyMap()) else vehicleDataRepository.observeWheelSpecs(vins)
        }

    private val nameFields = combine(
        nameInput,
        nameRequired,
        editingCustomerId,
    ) { name, required, editingId -> NameFields(name, required, editingId) }

    private val vehicleText = combine(
        vehicleDescription,
        vehiclePlate,
        vehicleDescriptionRequired,
        vehicleIdentifierRequired,
        vehicleVinError,
    ) { description, plate, descriptionRequired, identifierRequired, vinError ->
        VehicleText(description, plate, descriptionRequired, identifierRequired, vinError)
    }

    private val vehicleFields = combine(
        vehicleText,
        vehicleVin,
        editingVehicleId,
    ) { text, vin, editingId ->
        VehicleFields(
            description = text.description,
            plate = text.plate,
            descriptionRequired = text.descriptionRequired,
            identifierRequired = text.identifierRequired,
            vinError = text.vinError,
            vin = vin,
            editingId = editingId,
        )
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
        customerNotice,
    ) { customers, name, panel, notice ->
        CustomersUiState(
            customers = customers,
            nameInput = name.value,
            nameRequired = name.required,
            editingCustomerId = name.editingId,
            customerNotice = notice,
            selectedCustomerId = panel.selectedId,
            selectedCustomerName = customers.firstOrNull { it.id == panel.selectedId }?.displayName,
            vehicles = panel.vehicles,
            vehicleDescription = panel.fields.description,
            vehiclePlate = panel.fields.plate,
            vehicleVin = panel.fields.vin,
            vehicleDescriptionRequired = panel.fields.descriptionRequired,
            vehicleIdentifierRequired = panel.fields.identifierRequired,
            vehicleVinError = panel.fields.vinError,
            editingVehicleId = panel.fields.editingId,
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

    /** Puts a stored customer into the name field, so the name can be corrected. */
    fun onEditCustomer(customer: Customer) {
        editingCustomerId.value = customer.id
        nameInput.value = customer.displayName
        nameRequired.value = false
        customerNotice.value = null
    }

    /** Leaves the change mode and clears the field. */
    fun cancelCustomerEdit() {
        editingCustomerId.value = null
        nameInput.value = ""
        nameRequired.value = false
    }

    /** Creates a customer, or saves the change when a stored one is being edited. */
    fun saveCustomer() {
        val id = editingCustomerId.value
        if (id == null) {
            createCustomer()
            return
        }
        val draft = CustomerDraft(displayName = nameInput.value)
        viewModelScope.launch {
            when (customerRepository.update(id, draft, now())) {
                is CustomerUpdate.Updated -> {
                    editingCustomerId.value = null
                    nameInput.value = ""
                    nameRequired.value = false
                    customerNotice.value = null
                }

                is CustomerUpdate.Rejected -> nameRequired.value = true
                CustomerUpdate.NotFound -> customerNotice.value =
                    res(R.string.notice_customer_missing)
            }
        }
    }

    /**
     * Removes a customer. The vehicles stay without an owner, because the link
     * is provenance, not ownership.
     */
    fun deleteCustomer(id: CustomerId) {
        viewModelScope.launch {
            val removed = customerRepository.delete(id)
            if (editingCustomerId.value == id) {
                cancelCustomerEdit()
            }
            if (selectedCustomerId.value == id) {
                selectedCustomerId.value = null
                editingVehicleId.value = null
                clearVehicleInput()
            }
            customerNotice.value =
                if (removed) null else res(R.string.notice_customer_missing)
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
        if (value.isNotBlank() || vehicleVin.value.isNotBlank()) {
            vehicleIdentifierRequired.value = false
        }
    }

    fun onVehicleVinChange(value: String) {
        vehicleVin.value = value.uppercase()
            .filter { character -> character in '0'..'9' || character in 'A'..'Z' }
            .take(Vin.LENGTH)
        vehicleVinError.value = null
        if (vehicleVin.value.isNotBlank() || vehiclePlate.value.isNotBlank()) {
            vehicleIdentifierRequired.value = false
        }
    }

    /** Fills the form with a stored vehicle, so its values can be corrected. */
    fun onEditVehicle(vehicle: Vehicle) {
        editingVehicleId.value = vehicle.id
        vehicleDescription.value = vehicle.description
        vehiclePlate.value = vehicle.registrationPlate.orEmpty()
        vehicleVin.value = vehicle.vin?.value.orEmpty()
        vehicleDescriptionRequired.value = false
        vehicleIdentifierRequired.value = false
        vehicleVinError.value = null
        vehicleNotice.value = null
    }

    fun cancelVehicleEdit() {
        editingVehicleId.value = null
        clearVehicleInput()
    }

    /** Creates a vehicle, or saves the change when a stored one is being edited. */
    fun saveVehicle() {
        if (editingVehicleId.value == null) {
            createVehicle()
        } else {
            updateVehicle()
        }
    }

    /**
     * Creates a vehicle for the selected customer. The customer is optional in
     * the domain, but this panel only ever creates a linked one — the screen
     * describes provenance, not ownership.
     *
     * A VIN or a plate is required. When a VIN is given, the app also asks for
     * the vehicle data, so the customer row can show the wheel values stored
     * for that model. A failure there is reported, never hidden.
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

                is VehicleCreation.Rejected -> showVehicleErrors(result.errors)
            }
        }
    }

    private fun updateVehicle() {
        val id = editingVehicleId.value ?: return
        val customerId = selectedCustomerId.value ?: return
        val draft = VehicleDraft(
            customerId = customerId,
            description = vehicleDescription.value,
            registrationPlate = vehiclePlate.value,
            vin = vehicleVin.value,
        )
        viewModelScope.launch {
            when (val result = vehicleRepository.update(id, draft, now())) {
                is VehicleUpdate.Updated -> {
                    val vin = result.vehicle.vin?.value
                    clearVehicleInput()
                    vehicleNotice.value = null
                    vin?.let { value -> addVehicleData(value) }
                }

                is VehicleUpdate.Rejected -> showVehicleErrors(result.errors)
                VehicleUpdate.NotFound -> vehicleNotice.value = res(R.string.notice_vehicle_missing)
            }
        }
    }

    /** Removes a vehicle. The wheel values stored by VIN stay in the app. */
    fun deleteVehicle(id: VehicleId) {
        viewModelScope.launch {
            val removed = vehicleRepository.delete(id)
            if (editingVehicleId.value == id) {
                clearVehicleInput()
            }
            vehicleNotice.value =
                if (removed) null else res(R.string.notice_vehicle_missing)
        }
    }

    private fun showVehicleErrors(errors: List<VehicleValidationError>) {
        vehicleDescriptionRequired.value =
            errors.any { error -> error.field == VehicleField.DESCRIPTION }
        vehicleIdentifierRequired.value =
            errors.any { error -> error is VehicleValidationError.IdentifierRequired }
        vehicleVinError.value = errors
            .filterIsInstance<VehicleValidationError.InvalidVin>()
            .firstOrNull()
            ?.let { error -> describeVin(error.errors) }
    }

    private suspend fun addVehicleData(vin: String) {
        vehicleNotice.value = when (val outcome = vehicleDataRepository.lookup(vin, now())) {
            is VinLookupOutcome.Resolved -> outcome.problem?.let { problem -> UiText.Raw(problem) }
            is VinLookupOutcome.Unresolved -> UiText.Joined(
                listOf(
                    res(R.string.error_no_vehicle_data),
                    UiText.Raw(outcome.reason),
                ),
            )

            is VinLookupOutcome.InvalidVin -> describeVin(outcome.errors)
        }
    }

    private fun clearVehicleInput() {
        editingVehicleId.value = null
        vehicleDescription.value = ""
        vehiclePlate.value = ""
        vehicleVin.value = ""
        vehicleDescriptionRequired.value = false
        vehicleIdentifierRequired.value = false
        vehicleVinError.value = null
        vehicleNotice.value = null
    }

    private data class NameFields(
        val value: String,
        val required: Boolean,
        val editingId: CustomerId?,
    )

    private data class VehicleText(
        val description: String,
        val plate: String,
        val descriptionRequired: Boolean,
        val identifierRequired: Boolean,
        val vinError: UiText?,
    )

    private data class VehicleFields(
        val description: String,
        val plate: String,
        val descriptionRequired: Boolean,
        val identifierRequired: Boolean,
        val vinError: UiText?,
        val vin: String,
        val editingId: VehicleId?,
    )

    private data class Panel(
        val selectedId: CustomerId?,
        val vehicles: List<Vehicle>,
        val fields: VehicleFields,
        val notice: UiText?,
        val specs: Map<String, WheelSpec>,
    )
}
