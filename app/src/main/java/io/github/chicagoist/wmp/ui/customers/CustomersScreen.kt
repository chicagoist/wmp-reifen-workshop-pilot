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
import io.github.chicagoist.wmp.domain.repository.CustomerRepository
import io.github.chicagoist.wmp.domain.repository.VehicleRepository
import java.time.Instant

/**
 * Entry point of the customer screen.
 *
 * The repositories are passed in from the application container rather than
 * looked up inside the composable, so a preview or a test can supply its own.
 */
@Composable
fun CustomersRoute(
    customerRepository: CustomerRepository,
    vehicleRepository: VehicleRepository,
    modifier: Modifier = Modifier,
    now: () -> Instant = Instant::now,
) {
    val viewModel: CustomersViewModel = viewModel(
        factory = viewModelFactory {
            initializer { CustomersViewModel(customerRepository, vehicleRepository, now) }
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
            singleLine = true,
            isError = state.nameRequired,
            supportingText = if (state.nameRequired) {
                { Text("A customer needs a name.") }
            } else {
                null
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
                            state.vehicles.forEach { vehicle ->
                                Text(
                                    text = vehicle.registrationPlate
                                        ?.let { plate -> "${vehicle.description} · $plate" }
                                        ?: vehicle.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }

                        OutlinedTextField(
                            value = state.vehicleDescription,
                            onValueChange = onVehicleDescriptionChange,
                            label = { Text("Vehicle description") },
                            singleLine = true,
                            isError = state.vehicleDescriptionRequired,
                            supportingText = if (state.vehicleDescriptionRequired) {
                                { Text("A vehicle needs a description.") }
                            } else {
                                null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = state.vehiclePlate,
                            onValueChange = onVehiclePlateChange,
                            label = { Text("Registration plate (optional)") },
                            singleLine = true,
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
