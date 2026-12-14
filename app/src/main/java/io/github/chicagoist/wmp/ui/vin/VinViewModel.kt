package io.github.chicagoist.wmp.ui.vin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.chicagoist.wmp.domain.repository.VehicleDataRepository
import io.github.chicagoist.wmp.domain.vin.BodyType
import io.github.chicagoist.wmp.domain.vin.FuelType
import io.github.chicagoist.wmp.domain.vin.VehicleData
import io.github.chicagoist.wmp.domain.vin.Vin
import io.github.chicagoist.wmp.domain.vin.VinLookupOutcome
import io.github.chicagoist.wmp.domain.vin.WheelSpec
import io.github.chicagoist.wmp.domain.vin.WheelSpecDraft
import io.github.chicagoist.wmp.domain.vin.WheelSpecField
import io.github.chicagoist.wmp.domain.vin.WheelSpecSaveResult
import io.github.chicagoist.wmp.domain.vin.WheelSpecValidationError
import io.github.chicagoist.wmp.R
import io.github.chicagoist.wmp.ui.text.UiText
import io.github.chicagoist.wmp.ui.text.joined
import io.github.chicagoist.wmp.ui.text.res
import java.time.Instant
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the vehicle data screen shows. */
data class VinUiState(
    val vinInput: String = "",
    val busy: Boolean = false,
    val vinError: UiText? = null,
    val notice: UiText? = null,
    val vehicle: VehicleData? = null,
    val spec: WheelSpec? = null,
    val fromCache: Boolean = false,
    val manualOpen: Boolean = false,
    val makeInput: String = "",
    val modelInput: String = "",
    val yearInput: String = "",
    val bodyTypeInput: BodyType? = null,
    val fuelTypeInput: FuelType? = null,
    val tyreSizeInput: String = "",
    val boltCountInput: Int? = null,
    val torqueInput: String = "",
    val pressureFrontInput: String = "",
    val pressureRearInput: String = "",
    val sourceNoteInput: String = "",
    val manualError: UiText? = null,
)

/**
 * Presentation state for the vehicle data screen.
 *
 * The view model validates nothing itself: the VIN rules live in the domain
 * and the value rules live in [io.github.chicagoist.wmp.domain.vin.WheelSpecValidator].
 * It only turns the verdict into a sentence and keeps the input fields.
 *
 * The vehicle fields are filled from the VIN answer and stay editable, because
 * vPIC often has no model for a European car and the workshop document does.
 */
class VinViewModel(
    private val repository: VehicleDataRepository,
    private val now: () -> Instant = Instant::now,
) : ViewModel() {

    private val _state = MutableStateFlow(VinUiState())
    val state: StateFlow<VinUiState> = _state.asStateFlow()

    fun onVinChange(value: String) {
        _state.update {
            it.copy(
                vinInput = value.uppercase().filterNot { character -> character.isWhitespace() }
                    .take(Vin.LENGTH),
                vinError = null,
            )
        }
    }

    fun lookup() {
        if (_state.value.busy) return
        val input = _state.value.vinInput
        _state.update { it.copy(busy = true, vinError = null, notice = null) }

        viewModelScope.launch {
            when (val outcome = repository.lookup(input, now())) {
                is VinLookupOutcome.InvalidVin -> _state.update {
                    it.copy(
                        busy = false,
                        vehicle = null,
                        spec = null,
                        manualOpen = false,
                        vinError = describeVin(outcome.errors),
                    )
                }

                is VinLookupOutcome.Resolved -> _state.update { current ->
                    val resolved = current.copy(
                        busy = false,
                        vinInput = outcome.vehicle.vin.value,
                        vehicle = outcome.vehicle,
                        spec = outcome.spec,
                        fromCache = outcome.fromCache,
                        notice = outcome.problem?.let { problem -> UiText.Raw(problem) },
                        manualOpen = current.manualOpen && outcome.vehicle.makeAndModel != null,
                    )
                    // A fresh answer fills the form, but never overwrites text the
                    // mechanic is already typing.
                    if (current.manualOpen) resolved else resolved.copy(
                        makeInput = outcome.vehicle.make.orEmpty(),
                        modelInput = outcome.vehicle.model.orEmpty(),
                        yearInput = outcome.vehicle.modelYear?.toString().orEmpty(),
                    )
                }

                is VinLookupOutcome.Unresolved -> _state.update {
                    it.copy(
                        busy = false,
                        vehicle = null,
                        spec = null,
                        manualOpen = false,
                        vinError = UiText.Joined(
                            listOf(
                                res(R.string.error_no_vehicle_data),
                                UiText.Raw(outcome.reason),
                            ),
                        ),
                    )
                }
            }
        }
    }

    /**
     * Opens the form with the vehicle fields the VIN answer gave.
     *
     * The form opens even when vPIC returned no make or no model: a workshop
     * takes the model from the vehicle itself, and the stored values are
     * refused until the make and the model are present.
     */
    fun openManual() {
        val vehicle = _state.value.vehicle ?: return
        _state.update {
            it.copy(
                manualOpen = true,
                manualError = null,
                makeInput = it.makeInput.ifBlank { vehicle.make.orEmpty() },
                modelInput = it.modelInput.ifBlank { vehicle.model.orEmpty() },
                yearInput = it.yearInput.ifBlank { vehicle.modelYear?.toString().orEmpty() },
            )
        }
    }

    fun closeManual() {
        _state.update { it.copy(manualOpen = false, manualError = null) }
    }

    fun onMakeChange(value: String) {
        _state.update { it.copy(makeInput = value, manualError = null) }
    }

    fun onModelChange(value: String) {
        _state.update { it.copy(modelInput = value, manualError = null) }
    }

    fun onYearChange(value: String?) {
        _state.update { it.copy(yearInput = value.orEmpty(), manualError = null) }
    }

    fun onBodyTypeChange(value: BodyType?) {
        _state.update { it.copy(bodyTypeInput = value, manualError = null) }
    }

    fun onFuelTypeChange(value: FuelType?) {
        _state.update { it.copy(fuelTypeInput = value, manualError = null) }
    }

    fun onTyreSizeChange(value: String) {
        _state.update { it.copy(tyreSizeInput = value.take(MAX_TYRE_CHARS), manualError = null) }
    }

    fun onBoltCountChange(value: Int?) {
        _state.update { it.copy(boltCountInput = value, manualError = null) }
    }

    fun onTorqueChange(value: String) {
        _state.update { it.copy(torqueInput = value.digitsOnly(), manualError = null) }
    }

    fun onPressureFrontChange(value: String) {
        _state.update { it.copy(pressureFrontInput = value.barText(), manualError = null) }
    }

    fun onPressureRearChange(value: String) {
        _state.update { it.copy(pressureRearInput = value.barText(), manualError = null) }
    }

    fun onSourceNoteChange(value: String) {
        _state.update { it.copy(sourceNoteInput = value, manualError = null) }
    }

    /**
     * Stores the values the user read from a source they checked themselves.
     *
     * The pressures are typed in bar, the unit a German workshop uses, and are
     * stored in kPa so one unit is kept in the database.
     */
    fun saveManual() {
        val state = _state.value
        if (state.vehicle == null) return

        val draft = WheelSpecDraft(
            make = state.makeInput,
            model = state.modelInput,
            modelYear = state.yearInput.toIntOrNull(),
            bodyType = state.bodyTypeInput,
            fuelType = state.fuelTypeInput,
            tyreSize = state.tyreSizeInput,
            boltCount = state.boltCountInput,
            boltTorqueNm = state.torqueInput.takeUnless { it.isEmpty() }?.toIntOrNull(),
            pressureFrontKpa = state.pressureFrontInput.barToKpa(),
            pressureRearKpa = state.pressureRearInput.barToKpa(),
            sourceNote = state.sourceNoteInput,
        )

        viewModelScope.launch {
            when (val result = repository.saveWheelSpec(draft, now())) {
                is WheelSpecSaveResult.Saved -> _state.update {
                    it.copy(
                        spec = result.spec,
                        manualOpen = false,
                        manualError = null,
                        bodyTypeInput = null,
                        fuelTypeInput = null,
                        tyreSizeInput = "",
                        boltCountInput = null,
                        torqueInput = "",
                        pressureFrontInput = "",
                        pressureRearInput = "",
                        sourceNoteInput = "",
                    )
                }

                is WheelSpecSaveResult.Rejected -> _state.update {
                    it.copy(manualError = describeSpec(result.errors))
                }
            }
        }
    }

    private fun describeSpec(errors: List<WheelSpecValidationError>): UiText = joined(
        errors.map { error ->
            when (error) {
                WheelSpecValidationError.NoValues -> res(R.string.spec_error_no_values)
                WheelSpecValidationError.MakeOrModelRequired ->
                    res(R.string.spec_error_make_or_model)

                WheelSpecValidationError.SourceNoteRequired ->
                    res(R.string.spec_error_source_note)

                is WheelSpecValidationError.NotPositive -> when (error.field) {
                    WheelSpecField.BOLT_COUNT -> res(R.string.spec_error_bolt_count)
                    WheelSpecField.TORQUE -> res(R.string.spec_error_torque)
                    WheelSpecField.PRESSURE_FRONT -> res(R.string.spec_error_pressure_front)
                    WheelSpecField.PRESSURE_REAR -> res(R.string.spec_error_pressure_rear)
                }
            }
        },
    )

    private fun String.digitsOnly(): String = filter { it in '0'..'9' }.take(MAX_TORQUE_DIGITS)

    private fun String.barText(): String =
        filter { it in '0'..'9' || it == '.' || it == ',' }.take(MAX_BAR_CHARS)

    private fun String.barToKpa(): Int? {
        if (isBlank()) return null
        val bar = replace(',', '.').toDoubleOrNull() ?: return null
        return (bar * 100).roundToInt()
    }

    private companion object {
        const val MAX_TORQUE_DIGITS = 4
        const val MAX_BAR_CHARS = 5
        const val MAX_TYRE_CHARS = 24
    }
}
