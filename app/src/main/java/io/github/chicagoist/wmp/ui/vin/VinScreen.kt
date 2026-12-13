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
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.chicagoist.wmp.domain.repository.VehicleDataRepository
import io.github.chicagoist.wmp.domain.vin.BodyType
import io.github.chicagoist.wmp.domain.vin.FuelType
import io.github.chicagoist.wmp.domain.vin.VehicleData
import io.github.chicagoist.wmp.domain.vin.WheelSpec
import java.time.Instant
import java.time.ZoneId

/**
 * Entry point of the vehicle data screen.
 *
 * The repository is passed in from the application container, so a preview or
 * a test can supply its own. The camera state stays here and not in the view
 * model: it belongs to the screen, and the view model only ever sees the text
 * the scan produced.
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
    var scanning by remember { mutableStateOf(false) }

    if (scanning) {
        VinCameraScanner(
            onVinFound = { vin ->
                viewModel.onVinChange(vin)
                scanning = false
            },
            onClose = { scanning = false },
            modifier = modifier,
        )
        return
    }

    VinScreen(
        state = state,
        modifier = modifier,
        onVinChange = viewModel::onVinChange,
        onLookup = viewModel::lookup,
        onScan = { scanning = true },
        onOpenManual = viewModel::openManual,
        onCloseManual = viewModel::closeManual,
        onMakeChange = viewModel::onMakeChange,
        onModelChange = viewModel::onModelChange,
        onYearChange = viewModel::onYearChange,
        onBodyTypeChange = viewModel::onBodyTypeChange,
        onFuelTypeChange = viewModel::onFuelTypeChange,
        onTyreSizeChange = viewModel::onTyreSizeChange,
        onBoltCountChange = viewModel::onBoltCountChange,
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
    onScan: () -> Unit,
    onOpenManual: () -> Unit,
    onCloseManual: () -> Unit,
    onMakeChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onYearChange: (String?) -> Unit,
    onBodyTypeChange: (BodyType?) -> Unit,
    onFuelTypeChange: (FuelType?) -> Unit,
    onTyreSizeChange: (String) -> Unit,
    onBoltCountChange: (Int?) -> Unit,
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
            text = "Type the 17 characters of the VIN or read them with the camera. " +
                "The app asks NHTSA vPIC for the vehicle and keeps the answer on this device.",
            style = MaterialTheme.typography.bodySmall,
        )

        val vinError = state.vinError
        OutlinedTextField(
            value = state.vinInput,
            onValueChange = onVinChange,
            label = { Text("VIN") },
            placeholder = { Text("17 characters, e.g. WBADT43452G296706") },
            singleLine = true,
            isError = vinError != null,
            supportingText = {
                Text(
                    vinError
                        ?: "Printed on the VIN plate under the windscreen and in the " +
                        "registration document. 17 characters, no I, O or Q.",
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onLookup,
                enabled = !state.busy,
            ) {
                Text(if (state.busy) "Looking up…" else "Look up")
            }
            OutlinedButton(
                onClick = onScan,
                enabled = !state.busy,
            ) {
                Text("Read with the camera")
            }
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
            Surface(
                tonalElevation = 2.dp,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Where to look",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    whereToLook.forEach { hint ->
                        Text(
                            text = "• $hint",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            Text(
                text = "The values stay on this phone. To correct a value, save a newer one: " +
                    "the older row stays in the database as the history.",
                style = MaterialTheme.typography.bodySmall,
            )

            Text(
                text = "Vehicle",
                style = MaterialTheme.typography.titleSmall,
            )
            OutlinedTextField(
                value = state.makeInput,
                onValueChange = onMakeChange,
                label = { Text("Make") },
                placeholder = { Text("e.g. BMW") },
                singleLine = true,
                supportingText = {
                    Text("Filled from the VIN. Correct it from the registration document.")
                },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.modelInput,
                onValueChange = onModelChange,
                label = { Text("Model") },
                placeholder = { Text("e.g. 320d") },
                singleLine = true,
                supportingText = {
                    Text("Filled from the VIN. A European car often comes without a model.")
                },
                modifier = Modifier.fillMaxWidth(),
            )
            ChoiceField(
                label = "Model year",
                hint = "As printed in the registration document (field B).",
                selected = state.yearInput.toIntOrNull(),
                options = modelYears,
                onSelect = { year -> onYearChange(year?.toString()) },
            )
            ChoiceField(
                label = "Body type",
                hint = "Pick the closest shape. It is workshop wording, not a legal class.",
                selected = state.bodyTypeInput,
                options = bodyTypes,
                onSelect = onBodyTypeChange,
            )
            ChoiceField(
                label = "Fuel type",
                hint = "As printed in the registration document (field P.3).",
                selected = state.fuelTypeInput,
                options = fuelTypes,
                onSelect = onFuelTypeChange,
            )

            Text(
                text = "Wheels",
                style = MaterialTheme.typography.titleSmall,
            )
            OutlinedTextField(
                value = state.tyreSizeInput,
                onValueChange = onTyreSizeChange,
                label = { Text("Tyre size") },
                placeholder = { Text("e.g. 205/55 R16 91V") },
                singleLine = true,
                supportingText = { Text("On the tyre sidewall, and on the door-frame label.") },
                modifier = Modifier.fillMaxWidth(),
            )
            ChoiceField(
                label = "Wheel bolts",
                hint = "Count the bolts on one wheel. A centre-lock wheel has one nut.",
                selected = state.boltCountInput,
                options = boltCounts,
                onSelect = onBoltCountChange,
            )
            OutlinedTextField(
                value = state.torqueInput,
                onValueChange = onTorqueChange,
                label = { Text("Wheel bolt torque (N·m)") },
                placeholder = { Text("e.g. 130") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                supportingText = {
                    Text("Newton metres, one value for one bolt. From the manual or the journal.")
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = "Tyre pressure",
                style = MaterialTheme.typography.titleSmall,
            )
            OutlinedTextField(
                value = state.pressureFrontInput,
                onValueChange = onPressureFrontChange,
                label = { Text("Tyre pressure front (bar)") },
                placeholder = { Text("e.g. 2.2") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                supportingText = { Text("bar, as on the door-frame label or in the manual.") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.pressureRearInput,
                onValueChange = onPressureRearChange,
                label = { Text("Tyre pressure rear (bar)") },
                placeholder = { Text("e.g. 2.4") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                supportingText = { Text("bar. A loaded car often needs more; write that in the note.") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.sourceNoteInput,
                onValueChange = onSourceNoteChange,
                label = { Text("Where do the values come from?") },
                placeholder = { Text("e.g. Door-frame label, checked 13.12.2026") },
                singleLine = false,
                isError = manualError != null,
                supportingText = {
                    Text("Required. A page and a date in the workshop journal are enough.")
                },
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

/**
 * A read-only field that opens a list. The first entry clears the choice, so a
 * value filled in from the VIN answer can be removed again.
 *
 * A button and a [DropdownMenu] are used instead of the Material 3 exposed
 * dropdown box: the box API changed its anchor type between releases, and this
 * app only needs a labelled list.
 */
@Composable
private fun <T> ChoiceField(
    label: String,
    hint: String,
    selected: T?,
    options: List<Choice<T>>,
    onSelect: (T?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { option -> option.value == selected }?.label
        ?: "not specified"

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("$label: $selectedLabel")
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text("Not specified") },
                    onClick = {
                        onSelect(null)
                        expanded = false
                    },
                )
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label) },
                        onClick = {
                            onSelect(option.value)
                            expanded = false
                        },
                    )
                }
            }
        }
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private data class Choice<T>(val value: T, val label: String)

@Composable
private fun TechnicalValues(spec: WheelSpec?) {
    if (spec == null) {
        Text(
            text = "No values for this vehicle yet.",
            style = MaterialTheme.typography.bodyMedium,
        )
        return
    }

    spec.tyreSize?.let { Text("Tyre size: $it", style = MaterialTheme.typography.bodyLarge) }
    spec.boltCount?.let { Text("Wheel bolts: $it", style = MaterialTheme.typography.bodyLarge) }
    Text(
        text = "Wheel bolt torque: ${torqueText(spec.boltTorqueNm)}",
        style = MaterialTheme.typography.bodyLarge,
    )
    Text(
        text = "Tyre pressure front: ${pressureText(spec.pressureFrontKpa)}",
        style = MaterialTheme.typography.bodyLarge,
    )
    Text(
        text = "Tyre pressure rear: ${pressureText(spec.pressureRearKpa)}",
        style = MaterialTheme.typography.bodyLarge,
    )
    spec.bodyType?.let { Text("Body type: ${it.label}") }
    spec.fuelType?.let { Text("Fuel type: ${it.label}") }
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

private fun formatDate(instant: Instant): String =
    instant.atZone(ZoneId.systemDefault()).toLocalDate().toString()

/** The closed lists of the form. A value that is not here is not storable. */
private val modelYears = (2028 downTo 1980).map { year -> Choice(year, year.toString()) }

private val boltCounts = listOf(1, 3, 4, 5, 6, 8, 10).map { count -> Choice(count, count.toString()) }

private val bodyTypes = BodyType.entries.map { type -> Choice(type, type.label) }

private val fuelTypes = FuelType.entries.map { type -> Choice(type, type.label) }

/**
 * The hint the owner asked for. Each line names a place the mechanic can check
 * without buying data, in the order a workshop usually works.
 */
private val whereToLook = listOf(
    "Tyre size: printed on the tyre sidewall, and on the label in the door frame " +
        "or on the fuel flap.",
    "Wheel bolts: count the bolts on one wheel. A centre-lock wheel has one nut.",
    "Bolt torque: the workshop manual or the manufacturer's technical portal. It " +
        "depends on the bolt and on the rim.",
    "Tyre pressure: the label in the driver's door frame or on the fuel flap, the " +
        "owner's manual, and the manufacturer's portal.",
    "Model, year, body type and fuel type: the vehicle registration document " +
        "(Zulassungsbescheinigung Teil I) and the VIN plate.",
    "The workshop journal is a valid source: write the date and the page in the " +
        "note below.",
)
