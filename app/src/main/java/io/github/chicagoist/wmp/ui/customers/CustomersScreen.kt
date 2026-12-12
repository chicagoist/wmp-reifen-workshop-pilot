package io.github.chicagoist.wmp.ui.customers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.chicagoist.wmp.domain.repository.CustomerRepository
import java.time.Instant

/**
 * Entry point of the customer screen.
 *
 * The repository is passed in from the application container rather than looked
 * up inside the composable, so a preview or a test can supply its own.
 */
@Composable
fun CustomersRoute(
    repository: CustomerRepository,
    now: () -> Instant = Instant::now,
) {
    val viewModel: CustomersViewModel = viewModel(
        factory = viewModelFactory {
            initializer { CustomersViewModel(repository, now) }
        },
    )
    val state by viewModel.state.collectAsState()

    CustomersScreen(
        state = state,
        onNameChange = viewModel::onNameChange,
        onCreate = viewModel::createCustomer,
    )
}

@Composable
fun CustomersScreen(
    state: CustomersUiState,
    onNameChange: (String) -> Unit,
    onCreate: () -> Unit,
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

        Button(onClick = onCreate) {
            Text("Add customer")
        }

        if (state.customers.isEmpty()) {
            Text(
                text = "No customers yet.",
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.customers, key = { customer -> customer.id.value.toString() }) { customer ->
                    Column {
                        Text(
                            text = customer.displayName,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        customer.notes?.let { notes ->
                            Text(
                                text = notes,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }
}
