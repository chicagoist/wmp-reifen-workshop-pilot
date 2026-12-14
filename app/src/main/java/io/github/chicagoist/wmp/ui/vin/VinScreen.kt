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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.chicagoist.wmp.R
import io.github.chicagoist.wmp.domain.repository.VehicleDataRepository
import io.github.chicagoist.wmp.domain.vin.BodyType
import io.github.chicagoist.wmp.domain.vin.FuelType
import io.github.chicagoist.wmp.domain.vin.VehicleData
import io.github.chicagoist.wmp.domain.vin.WheelSpec
import io.github.chicagoist.wmp.ui.text.asString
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
            text = stringResource(R.string.screen_vin_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = stringResource(R.string.vin_screen_intro),
            style = MaterialTheme.typography.bodySmall,
        )

        val vinError = state.vinError?.asString()
        OutlinedTextField(
            value = state.vinInput,
            onValueChange = onVinChange,
            label = { Text(stringResource(R.string.vin_label)) },
            placeholder = { Text(stringResource(R.string.vin_placeholder)) },
            singleLine = true,
            isError = vinError != null,
            supportingText = {
                Text(vinError ?: stringResource(R.string.vin_hint))
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onLookup,
                enabled = !state.busy,
            ) {
                Text(
                    if (state.busy) {
                        stringResource(R.string.action_looking_up)
                    } else {
                        stringResource(R.string.action_look_up)
                    },
                )
            }
            OutlinedButton(
                onClick = onScan,
                enabled = !state.busy,
            ) {
                Text(stringResource(R.string.action_scan))
            }
        }

        state.notice?.let { notice ->
            Text(
                text = notice.asString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (state.fromCache) {
            Text(
                text = stringResource(R.string.from_cache),
                style = MaterialTheme.typography.bodySmall,
            )
        }

        val vehicle = state.vehicle ?: return@Column

        HorizontalDivider()

        Text(
            text = vehicleTitle(vehicle),
            style = MaterialTheme.typography.titleMedium,
        )
        vehicle.vehicleType?.let { Text(stringResource(R.string.vehicle_type, it)) }
        vehicle.series?.let { Text(stringResource(R.string.vehicle_series, it)) }
        vehicle.plantCountry?.let { Text(stringResource(R.string.vehicle_plant_country, it)) }
        vehicle.wmiManufacturer?.let {
            Text(stringResource(R.string.vehicle_manufacturer, vehicle.vin.wmi, it))
        }
        vehicle.wmiCountry?.let { Text(stringResource(R.string.vehicle_wmi_country, it)) }
        if (!vehicle.decodedOnline) {
            Text(
                text = stringResource(R.string.vehicle_offline_only),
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
            text = stringResource(R.string.section_bolts_pressure),
            style = MaterialTheme.typography.titleMedium,
        )
        TechnicalValues(spec = state.spec)

        val manualError = state.manualError?.asString()
        if (!state.manualOpen) {
            Button(onClick = onOpenManual) {
                Text(
                    if (state.spec == null) {
                        stringResource(R.string.action_add_values)
                    } else {
                        stringResource(R.string.action_add_newer_value)
                    },
                )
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
                        text = stringResource(R.string.section_where_to_look),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    whereToLook.forEach { hint ->
                        Text(
                            text = "• ${stringResource(hint)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.manual_stays_local),
                style = MaterialTheme.typography.bodySmall,
            )

            Text(
                text = stringResource(R.string.section_vehicle),
                style = MaterialTheme.typography.titleSmall,
            )
            OutlinedTextField(
                value = state.makeInput,
                onValueChange = onMakeChange,
                label = { Text(stringResource(R.string.make_label)) },
                placeholder = { Text(stringResource(R.string.make_placeholder)) },
                singleLine = true,
                supportingText = {
                    Text(stringResource(R.string.make_hint))
                },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.modelInput,
                onValueChange = onModelChange,
                label = { Text(stringResource(R.string.model_label)) },
                placeholder = { Text(stringResource(R.string.model_placeholder)) },
                singleLine = true,
                supportingText = {
                    Text(stringResource(R.string.model_hint))
                },
                modifier = Modifier.fillMaxWidth(),
            )
            ChoiceField(
                label = stringResource(R.string.year_label),
                hint = stringResource(R.string.year_hint),
                selected = state.yearInput.toIntOrNull(),
                options = modelYears,
                onSelect = { year -> onYearChange(year?.toString()) },
            )
            ChoiceField(
                label = stringResource(R.string.body_label),
                hint = stringResource(R.string.body_hint),
                selected = state.bodyTypeInput,
                options = bodyTypeChoices(),
                onSelect = onBodyTypeChange,
            )
            ChoiceField(
                label = stringResource(R.string.fuel_label),
                hint = stringResource(R.string.fuel_hint),
                selected = state.fuelTypeInput,
                options = fuelTypeChoices(),
                onSelect = onFuelTypeChange,
            )

            Text(
                text = stringResource(R.string.section_wheels),
                style = MaterialTheme.typography.titleSmall,
            )
            OutlinedTextField(
                value = state.tyreSizeInput,
                onValueChange = onTyreSizeChange,
                label = { Text(stringResource(R.string.tyre_size_label)) },
                placeholder = { Text(stringResource(R.string.tyre_size_placeholder)) },
                singleLine = true,
                supportingText = { Text(stringResource(R.string.tyre_size_hint)) },
                modifier = Modifier.fillMaxWidth(),
            )
            ChoiceField(
                label = stringResource(R.string.bolts_label),
                hint = stringResource(R.string.bolts_hint),
                selected = state.boltCountInput,
                options = boltCounts,
                onSelect = onBoltCountChange,
            )
            OutlinedTextField(
                value = state.torqueInput,
                onValueChange = onTorqueChange,
                label = { Text(stringResource(R.string.torque_label)) },
                placeholder = { Text(stringResource(R.string.torque_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                supportingText = {
                    Text(stringResource(R.string.torque_hint))
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = stringResource(R.string.section_pressure),
                style = MaterialTheme.typography.titleSmall,
            )
            OutlinedTextField(
                value = state.pressureFrontInput,
                onValueChange = onPressureFrontChange,
                label = { Text(stringResource(R.string.pressure_front_label)) },
                placeholder = { Text(stringResource(R.string.pressure_front_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                supportingText = { Text(stringResource(R.string.pressure_front_hint)) },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.pressureRearInput,
                onValueChange = onPressureRearChange,
                label = { Text(stringResource(R.string.pressure_rear_label)) },
                placeholder = { Text(stringResource(R.string.pressure_rear_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                supportingText = { Text(stringResource(R.string.pressure_rear_hint)) },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.sourceNoteInput,
                onValueChange = onSourceNoteChange,
                label = { Text(stringResource(R.string.source_label)) },
                placeholder = { Text(stringResource(R.string.source_placeholder)) },
                singleLine = false,
                isError = manualError != null,
                supportingText = {
                    Text(stringResource(R.string.source_hint))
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
                    Text(stringResource(R.string.action_save))
                }
                TextButton(onClick = onCloseManual) {
                    Text(stringResource(R.string.action_cancel))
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
        ?: stringResource(R.string.choice_unspecified)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.choice_line, label, selectedLabel))
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.choice_none)) },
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
            text = stringResource(R.string.values_none),
            style = MaterialTheme.typography.bodyMedium,
        )
        return
    }

    spec.tyreSize?.let {
        Text(stringResource(R.string.value_tyre_size, it), style = MaterialTheme.typography.bodyLarge)
    }
    spec.boltCount?.let {
        Text(
            stringResource(R.string.value_bolt_count, it),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    Text(
        text = stringResource(R.string.value_torque, torqueText(spec.boltTorqueNm)),
        style = MaterialTheme.typography.bodyLarge,
    )
    Text(
        text = stringResource(R.string.value_pressure_front, pressureText(spec.pressureFrontKpa)),
        style = MaterialTheme.typography.bodyLarge,
    )
    Text(
        text = stringResource(R.string.value_pressure_rear, pressureText(spec.pressureRearKpa)),
        style = MaterialTheme.typography.bodyLarge,
    )
    spec.bodyType?.let {
        Text(stringResource(R.string.value_body_type, it.label()))
    }
    spec.fuelType?.let {
        Text(stringResource(R.string.value_fuel_type, it.label()))
    }
    Text(
        text = stringResource(R.string.value_source, spec.sourceNote),
        style = MaterialTheme.typography.bodySmall,
    )
    spec.sourceUrl?.let { url ->
        Text(text = url, style = MaterialTheme.typography.bodySmall)
    }
    Text(
        text = stringResource(R.string.value_entered, formatDate(spec.enteredAt)),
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

@Composable
private fun bodyTypeChoices(): List<Choice<BodyType>> =
    BodyType.entries.map { type -> Choice(type, type.label()) }

@Composable
private fun fuelTypeChoices(): List<Choice<FuelType>> =
    FuelType.entries.map { type -> Choice(type, type.label()) }

/**
 * The hint the owner asked for. Each line names a place the mechanic can check
 * without buying data, in the order a workshop usually works.
 */
private val whereToLook = listOf(
    R.string.hint_tyre_size,
    R.string.hint_bolts,
    R.string.hint_torque,
    R.string.hint_pressure,
    R.string.hint_vehicle_fields,
    R.string.hint_journal,
)
