package io.github.chicagoist.wmp.ui.vin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.chicagoist.wmp.domain.repository.VehicleDataRepository
import io.github.chicagoist.wmp.domain.vin.VehicleData
import io.github.chicagoist.wmp.domain.vin.Vin
import io.github.chicagoist.wmp.domain.vin.VinError
import io.github.chicagoist.wmp.domain.vin.VinLookupOutcome
import io.github.chicagoist.wmp.domain.vin.WheelSpec
import io.github.chicagoist.wmp.domain.vin.WheelSpecDraft
import io.github.chicagoist.wmp.domain.vin.WheelSpecField
import io.github.chicagoist.wmp.domain.vin.WheelSpecSaveResult
import io.github.chicagoist.wmp.domain.vin.WheelSpecValidationError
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
    val vinError: String? = null,
    val notice: String? = null,
    val vehicle: VehicleData? = null,
    val spec: WheelSpec? = null,
    val fromCache: Boolean = false,
    val manualOpen: Boolean = false,
    val torqueInput: String = "",
    val pressureFrontInput: String = "",
    val pressureRearInput: String = "",
    val sourceNoteInput: String = "",
    val manualError: String? = null,
)

/**
 * Presentation state for the vehicle data screen.
 *
 * The view model validates nothing itself: the VIN rules live in the domain
 * and the value rules live in [io.github.chicagoist.wmp.domain.vin.WheelSpecValidator].
 * It only turns the verdict into a sentence and keeps the input fields.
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

                is VinLookupOutcome.Resolved -> _state.update {
                    it.copy(
                        busy = false,
                        vinInput = outcome.vehicle.vin.value,
                        vehicle = outcome.vehicle,
                        spec = outcome.spec,
                        fromCache = outcome.fromCache,
                        notice = outcome.problem,
                        manualOpen = it.manualOpen && outcome.vehicle.makeAndModel != null,
                    )
                }

                is VinLookupOutcome.Unresolved -> _state.update {
                    it.copy(
                        busy = false,
                        vehicle = null,
                        spec = null,
                        manualOpen = false,
                        vinError = "No vehicle data for this VIN. ${outcome.reason}",
                    )
                }
            }
        }
    }

    fun openManual() {
        _state.update { state ->
            if (state.vehicle?.makeAndModel == null) {
                state.copy(
                    manualError = "The make and the model are unknown, so no value can be " +
                        "stored for this vehicle yet.",
                )
            } else {
                state.copy(manualOpen = true, manualError = null)
            }
        }
    }

    fun closeManual() {
        _state.update { it.copy(manualOpen = false, manualError = null) }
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
        val vehicle = state.vehicle ?: return
        val (make, model) = vehicle.makeAndModel ?: return

        val draft = WheelSpecDraft(
            make = make,
            model = model,
            modelYear = vehicle.modelYear,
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

    private fun describeVin(errors: List<VinError>): String = errors.joinToString(" ") { error ->
        when (error) {
            VinError.WRONG_LENGTH -> "A VIN has 17 characters."
            VinError.ILLEGAL_LETTER -> "A VIN does not use the letters I, O or Q."
            VinError.NOT_ALPHANUMERIC -> "A VIN uses letters and digits only."
        }
    }

    private fun describeSpec(errors: List<WheelSpecValidationError>): String =
        errors.joinToString(" ") { error ->
            when (error) {
                WheelSpecValidationError.NoValues -> "Enter at least one value."
                WheelSpecValidationError.SourceNoteRequired ->
                    "Write down where the values come from."

                is WheelSpecValidationError.NotPositive -> when (error.field) {
                    WheelSpecField.TORQUE -> "The torque must be greater than zero."
                    WheelSpecField.PRESSURE_FRONT -> "The front pressure must be greater than zero."
                    WheelSpecField.PRESSURE_REAR -> "The rear pressure must be greater than zero."
                }
            }
        }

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
    }
}
