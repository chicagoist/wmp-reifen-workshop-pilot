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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.chicagoist.wmp.R
import io.github.chicagoist.wmp.domain.model.Customer
import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.model.Vehicle
import io.github.chicagoist.wmp.domain.model.VehicleId
import io.github.chicagoist.wmp.domain.repository.CustomerRepository
import io.github.chicagoist.wmp.domain.repository.VehicleDataRepository
import io.github.chicagoist.wmp.domain.repository.VehicleRepository
import io.github.chicagoist.wmp.ui.text.asString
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
            text = stringResource(R.string.screen_customers_title),
            style = MaterialTheme.typography.headlineSmall,
        )

        OutlinedTextField(
            value = state.nameInput,
            onValueChange = onNameChange,
            label = { Text(stringResource(R.string.customer_name_label)) },
            placeholder = { Text(stringResource(R.string.customer_name_placeholder)) },
            singleLine = true,
            isError = state.nameRequired,
            supportingText = {
                Text(
                    when {
                        state.nameRequired -> stringResource(R.string.customer_name_required)
                        editingCustomer -> stringResource(R.string.customer_name_edit_hint)
                        else -> stringResource(R.string.customer_name_hint)
                    },
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onSaveCustomer) {
                Text(
                    if (editingCustomer) {
                        stringResource(R.string.customer_save_name)
                    } else {
                        stringResource(R.string.customer_add)
                    },
                )
            }
            if (editingCustomer) {
                OutlinedButton(onClick = onCancelCustomerEdit) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        }

        state.customerNotice?.let { notice ->
            Text(
                text = notice.asString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        HorizontalDivider()

        if (state.customers.isEmpty()) {
            Text(
                text = stringResource(R.string.customers_empty),
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            Text(
                text = stringResource(R.string.customers_tap_hint),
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
                                Text(stringResource(R.string.action_edit_name))
                            }
                            TextButton(
                                onClick = {
                                    pendingDelete = PendingDelete.Customer(
                                        id = customer.id,
                                        name = customer.displayName,
                                    )
                                },
                            ) {
                                Text(stringResource(R.string.action_delete))
                            }
                        }

                        if (selected) {
                            if (state.vehicles.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.vehicles_empty),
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
                                    text = notice.asString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }

                            OutlinedTextField(
                                value = state.vehicleDescription,
                                onValueChange = onVehicleDescriptionChange,
                                label = {
                                    Text(stringResource(R.string.vehicle_description_label))
                                },
                                placeholder = {
                                    Text(stringResource(R.string.vehicle_description_placeholder))
                                },
                                singleLine = true,
                                isError = state.vehicleDescriptionRequired,
                                supportingText = {
                                    Text(
                                        if (state.vehicleDescriptionRequired) {
                                            stringResource(R.string.vehicle_description_required)
                                        } else {
                                            stringResource(R.string.vehicle_description_hint)
                                        },
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )

                            OutlinedTextField(
                                value = state.vehiclePlate,
                                onValueChange = onVehiclePlateChange,
                                label = { Text(stringResource(R.string.vehicle_plate_label)) },
                                placeholder = {
                                    Text(stringResource(R.string.vehicle_plate_placeholder))
                                },
                                singleLine = true,
                                isError = state.vehicleIdentifierRequired,
                                supportingText = {
                                    Text(
                                        if (state.vehicleIdentifierRequired) {
                                            stringResource(R.string.vehicle_identifier_required)
                                        } else {
                                            stringResource(R.string.vehicle_plate_hint)
                                        },
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )

                            val vinError = state.vehicleVinError?.asString()
                            OutlinedTextField(
                                value = state.vehicleVin,
                                onValueChange = onVehicleVinChange,
                                label = { Text(stringResource(R.string.vin_label)) },
                                placeholder = {
                                    Text(stringResource(R.string.vehicle_vin_placeholder))
                                },
                                singleLine = true,
                                isError = vinError != null || state.vehicleIdentifierRequired,
                                supportingText = {
                                    Text(
                                        vinError
                                            ?: if (state.vehicleIdentifierRequired) {
                                                stringResource(R.string.vehicle_vin_required_short)
                                            } else {
                                                stringResource(R.string.vehicle_vin_hint)
                                            },
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onSaveVehicle) {
                                    Text(
                                        if (editingVehicle) {
                                            stringResource(R.string.vehicle_save_changes)
                                        } else {
                                            stringResource(R.string.vehicle_add)
                                        },
                                    )
                                }
                                if (editingVehicle) {
                                    OutlinedButton(onClick = onCancelVehicleEdit) {
                                        Text(stringResource(R.string.action_cancel))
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
                        is PendingDelete.Customer -> stringResource(R.string.delete_customer_title)
                        is PendingDelete.Vehicle -> stringResource(R.string.delete_vehicle_title)
                    },
                )
            },
            text = {
                Text(
                    when (pending) {
                        is PendingDelete.Customer ->
                            stringResource(R.string.delete_customer_text, pending.name)

                        is PendingDelete.Vehicle ->
                            stringResource(R.string.delete_vehicle_text, pending.text)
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
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_keep))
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
            text = stringResource(
                R.string.vehicle_row_title,
                number,
                vehicleDescriptionLine(vehicle),
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = stringResource(
                R.string.vehicle_row_owner,
                owner ?: stringResource(R.string.owner_unknown),
            ),
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            text = vehicle.vin
                ?.let { vin -> stringResource(R.string.vehicle_row_vin, vin.value) }
                ?: stringResource(R.string.vehicle_row_vin_missing),
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            text = values ?: stringResource(R.string.vehicle_row_no_values),
            style = MaterialTheme.typography.bodySmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onEdit) {
                Text(stringResource(R.string.action_edit))
            }
            TextButton(onClick = onDelete) {
                Text(stringResource(R.string.action_delete))
            }
        }
    }
}
