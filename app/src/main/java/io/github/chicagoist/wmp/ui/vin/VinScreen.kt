package io.github.chicagoist.wmp.ui.vin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.chicagoist.wmp.domain.repository.VehicleDataRepository
import io.github.chicagoist.wmp.domain.vin.VehicleData
import io.github.chicagoist.wmp.domain.vin.WheelSpec
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/**
 * Entry point of the vehicle data screen.
 *
 * The repository is passed in from the application container, so a preview or
 * a test can supply its own.
 */
@Composable
fun VinRoute(
    repository: VehicleDataRepository,
    modifier: Modifier = Modifier,
    now: () -> Instant = Instant::now,
) {
    val viewModel: VinViewModel = viewModel(
        factory = viewModelFactory {
            initializer { VinViewModel(repository, now) }
        },
    )
    val state by viewModel.state.collectAsState()

    VinScreen(
        state = state,
        modifier = modifier,
        onVinChange = viewModel::onVinChange,
        onLookup = viewModel::lookup,
        onOpenManual = viewModel::openManual,
        onCloseManual = viewModel::closeManual,
        onTorqueChange = viewModel::onTorqueChange,
        onPressureFrontChange = viewModel::onPressureFrontChange,
        onPressureRearChange = viewModel::onPressureRearChange,
        onSourceNoteChange = viewModel::onSourceNoteChange,
        onSaveManual = viewModel::saveManual,
    )
}

@Composable
fun VinScreen(
    state: VinUiState,
    onVinChange: (String) -> Unit,
    onLookup: () -> Unit,
    onOpenManual: () -> Unit,
    onCloseManual: () -> Unit,
    onTorqueChange: (String) -> Unit,
    onPressureFrontChange: (String) -> Unit,
    onPressureRearChange: (String) -> Unit,
    onSourceNoteChange: (String) -> Unit,
    onSaveManual: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Wheels by VIN",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = "Type the 17 characters of the VIN. The app asks NHTSA vPIC for the " +
                "vehicle and keeps the answer on this device.",
            style = MaterialTheme.typography.bodySmall,
        )

        val vinError = state.vinError
        OutlinedTextField(
            value = state.vinInput,
            onValueChange = onVinChange,
            label = { Text("VIN") },
            singleLine = true,
            isError = vinError != null,
            supportingText = if (vinError != null) {
                { Text(vinError) }
            } else {
                null
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Button(
            onClick = onLookup,
            enabled = !state.busy,
        ) {
            Text(if (state.busy) "Looking up…" else "Look up")
        }

        state.notice?.let { notice ->
            Text(
                text = notice,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (state.fromCache) {
            Text(
                text = "This answer comes from the local cache.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        val vehicle = state.vehicle ?: return@Column

        HorizontalDivider()

        Text(
            text = vehicleTitle(vehicle),
            style = MaterialTheme.typography.titleMedium,
        )
        vehicle.vehicleType?.let { Text("Type: $it") }
        vehicle.series?.let { Text("Series: $it") }
        vehicle.plantCountry?.let { Text("Plant country: $it") }
        vehicle.wmiManufacturer?.let { Text("Manufacturer (WMI ${vehicle.vin.wmi}): $it") }
        vehicle.wmiCountry?.let { Text("WMI country: $it") }
        if (!vehicle.decodedOnline) {
            Text(
                text = "This data comes from the local manufacturer list only. " +
                    "The model and the year are missing.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        vehicle.hints.forEach { hint ->
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        HorizontalDivider()

        Text(
            text = "Wheel bolts and tyre pressure",
            style = MaterialTheme.typography.titleMedium,
        )
        TechnicalValues(spec = state.spec)

        val manualError = state.manualError
        if (!state.manualOpen) {
            Button(onClick = onOpenManual) {
                Text(if (state.spec == null) "Add the values manually" else "Add a newer value")
            }
        } else {
            Text(
                text = "Values from bar are stored as kPa. Write down the source, so the " +
                    "workshop can check the number later.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedTextField(
                value = state.torqueInput,
                onValueChange = onTorqueChange,
                label = { Text("Wheel bolt torque (N·m)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.pressureFrontInput,
                onValueChange = onPressureFrontChange,
                label = { Text("Tyre pressure front (bar)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.pressureRearInput,
                onValueChange = onPressureRearChange,
                label = { Text("Tyre pressure rear (bar)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.sourceNoteInput,
                onValueChange = onSourceNoteChange,
                label = { Text("Where do the values come from?") },
                singleLine = false,
                isError = manualError != null,
                modifier = Modifier.fillMaxWidth(),
            )
            if (manualError != null) {
                Text(
                    text = manualError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSaveManual) {
                    Text("Save")
                }
                TextButton(onClick = onCloseManual) {
                    Text("Cancel")
                }
            }
        }
    }
}

@Composable
private fun TechnicalValues(spec: WheelSpec?) {
    if (spec == null) {
        Text(
            text = "No values for this vehicle yet.",
            style = MaterialTheme.typography.bodyMedium,
        )
        return
    }

    Text(
        text = "Wheel bolt torque: ${spec.boltTorqueNm?.let { "$it N·m" } ?: "no data"}",
        style = MaterialTheme.typography.bodyLarge,
    )
    Text(
        text = "Tyre pressure front: ${formatPressure(spec.pressureFrontKpa)}",
        style = MaterialTheme.typography.bodyLarge,
    )
    Text(
        text = "Tyre pressure rear: ${formatPressure(spec.pressureRearKpa)}",
        style = MaterialTheme.typography.bodyLarge,
    )
    Text(
        text = "Source: ${spec.sourceNote}",
        style = MaterialTheme.typography.bodySmall,
    )
    spec.sourceUrl?.let { url ->
        Text(text = url, style = MaterialTheme.typography.bodySmall)
    }
    Text(
        text = "Entered ${formatDate(spec.enteredAt)}",
        style = MaterialTheme.typography.bodySmall,
    )
}

private fun vehicleTitle(vehicle: VehicleData): String {
    val make = vehicle.make ?: return vehicle.vin.value
    val model = vehicle.model
    val year = vehicle.modelYear
    return listOfNotNull(
        make,
        model,
        year?.toString(),
    ).joinToString(" ")
}

private fun formatPressure(kpa: Int?): String =
    kpa?.let { String.format(Locale.GERMAN, "%.2f bar (%d kPa)", it / 100.0, it) } ?: "no data"

private fun formatDate(instant: Instant): String =
    instant.atZone(ZoneId.systemDefault()).toLocalDate().toString()
