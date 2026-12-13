package io.github.chicagoist.wmp.ui.customers

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.model.Vehicle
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
        onCreateCustomer = viewModel::createCustomer,
        onSelectCustomer = viewModel::selectCustomer,
        onVehicleDescriptionChange = viewModel::onVehicleDescriptionChange,
        onVehiclePlateChange = viewModel::onVehiclePlateChange,
        onVehicleVinChange = viewModel::onVehicleVinChange,
        onCreateVehicle = viewModel::createVehicle,
    )
}

@Composable
fun CustomersScreen(
    state: CustomersUiState,
    onNameChange: (String) -> Unit,
    onCreateCustomer: () -> Unit,
    onSelectCustomer: (CustomerId) -> Unit,
    onVehicleDescriptionChange: (String) -> Unit,
    onVehiclePlateChange: (String) -> Unit,
    onVehicleVinChange: (String) -> Unit,
    onCreateVehicle: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
                    } else {
                        "The name is the owner of every vehicle in this panel."
                    },
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Button(onClick = onCreateCustomer) {
            Text("Add customer")
        }

        HorizontalDivider()

        if (state.customers.isEmpty()) {
            Text(
                text = "No customers yet.",
                style = MaterialTheme.typography.bodyMedium,
            )
            return@Column
        }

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
                                        "Make, model and colour. Two cars with the same text are " +
                                            "told apart by the plate or the VIN."
                                    },
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = state.vehiclePlate,
                            onValueChange = onVehiclePlateChange,
                            label = { Text("Registration plate (optional)") },
                            placeholder = { Text("e.g. B-AB 1234") },
                            singleLine = true,
                            supportingText = {
                                Text("Optional. A plate makes the car easy to find on the yard.")
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        val vinError = state.vehicleVinError
                        OutlinedTextField(
                            value = state.vehicleVin,
                            onValueChange = onVehicleVinChange,
                            label = { Text("VIN (optional)") },
                            placeholder = { Text("17 characters, e.g. WBA…") },
                            singleLine = true,
                            isError = vinError != null,
                            supportingText = {
                                Text(
                                    vinError
                                        ?: "17 characters, no I, O or Q. The VIN brings the " +
                                        "wheel values to this row.",
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Button(onClick = onCreateVehicle) {
                            Text("Add vehicle")
                        }
                    }
                }
            }
        }
    }
}

/**
 * One vehicle of a customer.
 *
 * The number and the owner are shown because a workshop often has two cars
 * with the same description. The wheel values come from the vehicle data
 * screen, keyed by the VIN; a vehicle without a VIN, or without a stored
 * value, says so instead of showing a number the workshop never confirmed.
 */
@Composable
private fun VehicleRow(vehicle: Vehicle, number: Int, owner: String?, values: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "Vehicle $number · " + (vehicle.registrationPlate
                ?.let { plate -> "${vehicle.description} · $plate" }
                ?: vehicle.description),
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
    }
}
