package io.github.chicagoist.wmp.ui.customers

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.chicagoist.wmp.domain.model.Customer
import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.model.Vehicle
import io.github.chicagoist.wmp.domain.model.VehicleId
import io.github.chicagoist.wmp.domain.repository.CustomerRepository
import io.github.chicagoist.wmp.domain.repository.VehicleDataRepository
import io.github.chicagoist.wmp.domain.repository.VehicleRepository
import io.github.chicagoist.wmp.ui.vin.wheelValuesLine
import java.time.Instant

/**
 * Entry point of the customer screen.
 *
 * The repositories are passed in from the application container rather than
 * looked up inside the composable, so a preview or a test can supply its own.
 * The vehicle data repository is here because a vehicle row shows the wheel
 * values stored for its VIN.
 */
@Composable
fun CustomersRoute(
    customerRepository: CustomerRepository,
    vehicleRepository: VehicleRepository,
    vehicleDataRepository: VehicleDataRepository,
    modifier: Modifier = Modifier,
    now: () -> Instant = Instant::now,
) {
    val viewModel: CustomersViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                CustomersViewModel(
                    customerRepository = customerRepository,
                    vehicleRepository = vehicleRepository,
                    vehicleDataRepository = vehicleDataRepository,
                    now = now,
                )
            }
        },
    )
    val state by viewModel.state.collectAsState()

    CustomersScreen(
        state = state,
        modifier = modifier,
        onNameChange = viewModel::onNameChange,
        onSaveCustomer = viewModel::saveCustomer,
        onCancelCustomerEdit = viewModel::cancelCustomerEdit,
        onEditCustomer = viewModel::onEditCustomer,
        onDeleteCustomer = viewModel::deleteCustomer,
        onSelectCustomer = viewModel::selectCustomer,
        onVehicleDescriptionChange = viewModel::onVehicleDescriptionChange,
        onVehiclePlateChange = viewModel::onVehiclePlateChange,
        onVehicleVinChange = viewModel::onVehicleVinChange,
        onSaveVehicle = viewModel::saveVehicle,
        onCancelVehicleEdit = viewModel::cancelVehicleEdit,
        onEditVehicle = viewModel::onEditVehicle,
        onDeleteVehicle = viewModel::deleteVehicle,
    )
}

/** What the confirm dialog is about. Nothing is deleted before a second tap. */
private sealed interface PendingDelete {
    data class Customer(val id: CustomerId, val name: String) : PendingDelete
    data class Vehicle(val id: VehicleId, val text: String) : PendingDelete
}

@Composable
fun CustomersScreen(
    state: CustomersUiState,
    onNameChange: (String) -> Unit,
    onSaveCustomer: () -> Unit,
    onCancelCustomerEdit: () -> Unit,
    onEditCustomer: (Customer) -> Unit,
    onDeleteCustomer: (CustomerId) -> Unit,
    onSelectCustomer: (CustomerId) -> Unit,
    onVehicleDescriptionChange: (String) -> Unit,
    onVehiclePlateChange: (String) -> Unit,
    onVehicleVinChange: (String) -> Unit,
    onSaveVehicle: () -> Unit,
    onCancelVehicleEdit: () -> Unit,
    onEditVehicle: (Vehicle) -> Unit,
    onDeleteVehicle: (VehicleId) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingDelete by remember { mutableStateOf<PendingDelete?>(null) }
    val editingCustomer = state.editingCustomerId != null
    val editingVehicle = state.editingVehicleId != null

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Customers",
            style = MaterialTheme.typography.headlineSmall,
        )

        OutlinedTextField(
            value = state.nameInput,
            onValueChange = onNameChange,
            label = { Text("Customer name") },
            placeholder = { Text("e.g. Autohaus Nord") },
            singleLine = true,
            isError = state.nameRequired,
            supportingText = {
                Text(
                    if (state.nameRequired) {
                        "A customer needs a name."
                    } else if (editingCustomer) {
                        "Change the name and tap Save."
                    } else {
                        "The name is the owner of every vehicle in this panel."
                    },
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onSaveCustomer) {
                Text(if (editingCustomer) "Save name" else "Add customer")
            }
            if (editingCustomer) {
                OutlinedButton(onClick = onCancelCustomerEdit) {
                    Text("Cancel")
                }
            }
        }

        state.customerNotice?.let { notice ->
            Text(
                text = notice,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        HorizontalDivider()

        if (state.customers.isEmpty()) {
            Text(
                text = "No customers yet.",
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            Text(
                text = "Tap a customer to see its vehicles.",
                style = MaterialTheme.typography.bodySmall,
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.customers, key = { customer -> customer.id.value.toString() }) { customer ->
                    val selected = customer.id == state.selectedCustomerId
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectCustomer(customer.id) },
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = customer.displayName,
                            style = if (selected) {
                                MaterialTheme.typography.titleMedium
                            } else {
                                MaterialTheme.typography.bodyLarge
                            },
                        )
                        customer.notes?.let { notes ->
                            Text(
                                text = notes,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { onEditCustomer(customer) }) {
                                Text("Edit name")
                            }
                            TextButton(
                                onClick = {
                                    pendingDelete = PendingDelete.Customer(
                                        id = customer.id,
                                        name = customer.displayName,
                                    )
                                },
                            ) {
                                Text("Delete")
                            }
                        }

                        if (selected) {
                            if (state.vehicles.isEmpty()) {
                                Text(
                                    text = "No vehicles yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            } else {
                                state.vehicles.forEachIndexed { index, vehicle ->
                                    VehicleRow(
                                        number = index + 1,
                                        vehicle = vehicle,
                                        owner = state.selectedCustomerName,
                                        values = state.vehicleSpecs[vehicle.id]
                                            ?.let { spec -> wheelValuesLine(spec) },
                                        onEdit = { onEditVehicle(vehicle) },
                                        onDelete = {
                                            pendingDelete = PendingDelete.Vehicle(
                                                id = vehicle.id,
                                                text = vehicleDescriptionLine(vehicle),
                                            )
                                        },
                                    )
                                }
                            }

                            state.vehicleNotice?.let { notice ->
                                Text(
                                    text = notice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }

                            OutlinedTextField(
                                value = state.vehicleDescription,
                                onValueChange = onVehicleDescriptionChange,
                                label = { Text("Vehicle description") },
                                placeholder = { Text("e.g. BMW 320d, black") },
                                singleLine = true,
                                isError = state.vehicleDescriptionRequired,
                                supportingText = {
                                    Text(
                                        if (state.vehicleDescriptionRequired) {
                                            "A vehicle needs a description."
                                        } else {
                                            "Make, model and colour. Two cars with the same text " +
                                                "are told apart by the plate or the VIN."
                                        },
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )

                            OutlinedTextField(
                                value = state.vehiclePlate,
                                onValueChange = onVehiclePlateChange,
                                label = { Text("Registration plate") },
                                placeholder = { Text("e.g. B-AB 1234") },
                                singleLine = true,
                                isError = state.vehicleIdentifierRequired,
                                supportingText = {
                                    Text(
                                        if (state.vehicleIdentifierRequired) {
                                            "Enter a plate or a VIN, or both."
                                        } else {
                                            "A plate or a VIN is required. It makes the car easy " +
                                                "to find on the yard."
                                        },
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )

                            val vinError = state.vehicleVinError
                            OutlinedTextField(
                                value = state.vehicleVin,
                                onValueChange = onVehicleVinChange,
                                label = { Text("VIN") },
                                placeholder = { Text("17 characters, e.g. WBA…") },
                                singleLine = true,
                                isError = vinError != null || state.vehicleIdentifierRequired,
                                supportingText = {
                                    Text(
                                        vinError
                                            ?: if (state.vehicleIdentifierRequired) {
                                                "Enter a VIN or a plate, or both."
                                            } else {
                                                "17 characters, no I, O or Q. A VIN or a plate " +
                                                    "is required."
                                            },
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onSaveVehicle) {
                                    Text(if (editingVehicle) "Save changes" else "Add vehicle")
                                }
                                if (editingVehicle) {
                                    OutlinedButton(onClick = onCancelVehicleEdit) {
                                        Text("Cancel")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { pending ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = {
                Text(
                    when (pending) {
                        is PendingDelete.Customer -> "Delete this customer?"
                        is PendingDelete.Vehicle -> "Delete this vehicle?"
                    },
                )
            },
            text = {
                Text(
                    when (pending) {
                        is PendingDelete.Customer ->
                            "${pending.name} will be removed. Its vehicles stay in the app, " +
                                "without an owner."
                        is PendingDelete.Vehicle ->
                            "${pending.text} will be removed. The wheel values stored for its " +
                                "VIN stay in the app."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (pending) {
                            is PendingDelete.Customer -> onDeleteCustomer(pending.id)
                            is PendingDelete.Vehicle -> onDeleteVehicle(pending.id)
                        }
                        pendingDelete = null
                    },
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Keep")
                }
            },
        )
    }
}

/** The text a dialog uses for one vehicle. */
private fun vehicleDescriptionLine(vehicle: Vehicle): String =
    vehicle.registrationPlate
        ?.let { plate -> "${vehicle.description} · $plate" }
        ?: vehicle.vin?.let { vin -> "${vehicle.description} · ${vin.value}" }
        ?: vehicle.description

/**
 * One vehicle of a customer.
 *
 * The number and the owner are shown because a workshop often has two cars
 * with the same description. The wheel values come from the vehicle data
 * screen, keyed by the VIN; a vehicle without a VIN, or without a stored
 * value, says so instead of showing a number the workshop never confirmed.
 */
@Composable
private fun VehicleRow(
    vehicle: Vehicle,
    number: Int,
    owner: String?,
    values: String?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "Vehicle $number · " + vehicleDescriptionLine(vehicle),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = "Owner: ${owner ?: "not known"}",
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            text = vehicle.vin?.let { vin -> "VIN: ${vin.value}" } ?: "VIN: not entered",
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            text = values ?: "No wheel values for this vehicle yet.",
            style = MaterialTheme.typography.bodySmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onEdit) {
                Text("Edit")
            }
            TextButton(onClick = onDelete) {
                Text("Delete")
            }
        }
    }
}
