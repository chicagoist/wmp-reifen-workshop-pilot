package io.github.chicagoist.wmp.ui.vin

import io.github.chicagoist.wmp.R
import io.github.chicagoist.wmp.domain.repository.VehicleDataRepository
import io.github.chicagoist.wmp.domain.vin.BodyType
import io.github.chicagoist.wmp.domain.vin.FuelType
import io.github.chicagoist.wmp.domain.vin.VehicleData
import io.github.chicagoist.wmp.domain.vin.Vin
import io.github.chicagoist.wmp.domain.vin.VinError
import io.github.chicagoist.wmp.domain.vin.VinLookupOutcome
import io.github.chicagoist.wmp.domain.vin.VinParseResult
import io.github.chicagoist.wmp.domain.vin.WheelSpec
import io.github.chicagoist.wmp.domain.vin.WheelSpecDraft
import io.github.chicagoist.wmp.domain.vin.WheelSpecSaveResult
import io.github.chicagoist.wmp.domain.vin.WheelSpecValidationError
import io.github.chicagoist.wmp.ui.text.UiText
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VinViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeVehicleDataRepository()
    private val fixedNow = Instant.parse("2026-12-13T10:00:00Z")

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = VinViewModel(repository) { fixedNow }

    @Test
    fun `a resolved lookup fills the vehicle and clears the error`() = runTest(dispatcher) {
        repository.outcome = VinLookupOutcome.Resolved(
            vehicle = vehicle(),
            spec = null,
            fromCache = true,
        )
        val viewModel = viewModel()

        viewModel.onVinChange("  wbadT43452g296706 ")
        viewModel.lookup()
        advanceUntilIdle()

        assertEquals("WBADT43452G296706", viewModel.state.value.vinInput)
        assertEquals("BMW", viewModel.state.value.vehicle?.make)
        assertEquals("525i", viewModel.state.value.vehicle?.model)
        assertTrue(viewModel.state.value.fromCache)
        assertNull(viewModel.state.value.vinError)
        assertFalse(viewModel.state.value.busy)
    }

    @Test
    fun `an invalid vin is reported and no lookup happens`() = runTest(dispatcher) {
        repository.outcome = VinLookupOutcome.InvalidVin(listOf(VinError.WRONG_LENGTH))
        val viewModel = viewModel()

        viewModel.onVinChange("12345")
        viewModel.lookup()
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.vin_error_wrong_length), viewModel.state.value.vinError)
        assertNull(viewModel.state.value.vehicle)
        assertEquals(1, repository.lookups)
    }

    @Test
    fun `an unresolved lookup shows the reason and hides the manual form`() = runTest(dispatcher) {
        repository.outcome = VinLookupOutcome.Unresolved(
            vin = parseVin(),
            reason = "No answer from vPIC: offline.",
        )
        val viewModel = viewModel()

        viewModel.onVinChange("WBADT43452G296706")
        viewModel.lookup()
        advanceUntilIdle()

        val error = viewModel.state.value.vinError as UiText.Joined
        assertTrue(error.parts.contains(UiText.Res(R.string.error_no_vehicle_data)))
        assertTrue(error.parts.contains(UiText.Raw("No answer from vPIC: offline.")))
        assertNull(viewModel.state.value.vehicle)
        assertFalse(viewModel.state.value.manualOpen)
    }

    @Test
    fun `pressures typed in bar are stored in kPa`() = runTest(dispatcher) {
        repository.outcome = VinLookupOutcome.Resolved(vehicle(), spec = null, fromCache = false)
        val viewModel = viewModel()
        viewModel.onVinChange("WBADT43452G296706")
        viewModel.lookup()
        advanceUntilIdle()

        viewModel.onTorqueChange("130 Nm")
        viewModel.onPressureFrontChange("2,2")
        viewModel.onPressureRearChange("2.4")
        viewModel.onSourceNoteChange("BMW owner's manual")
        viewModel.saveManual()
        advanceUntilIdle()

        val draft = repository.savedDraft!!
        assertEquals(130, draft.boltTorqueNm)
        assertEquals(220, draft.pressureFrontKpa)
        assertEquals(240, draft.pressureRearKpa)
        assertEquals("BMW", draft.make)
        assertEquals("525i", draft.model)
        assertEquals(2002, draft.modelYear)
    }

    @Test
    fun `a rejected save shows the error and keeps the form open`() = runTest(dispatcher) {
        repository.outcome = VinLookupOutcome.Resolved(vehicle(), spec = null, fromCache = false)
        repository.saveResult = WheelSpecSaveResult.Rejected(
            listOf(WheelSpecValidationError.SourceNoteRequired),
        )
        val viewModel = viewModel()
        viewModel.onVinChange("WBADT43452G296706")
        viewModel.lookup()
        advanceUntilIdle()
        viewModel.openManual()
        advanceUntilIdle()

        viewModel.onTorqueChange("130")
        viewModel.saveManual()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.manualOpen)
        assertEquals(
            UiText.Res(R.string.spec_error_source_note),
            viewModel.state.value.manualError,
        )
    }

    @Test
    fun `a saved spec is shown and the form is cleared`() = runTest(dispatcher) {
        repository.outcome = VinLookupOutcome.Resolved(vehicle(), spec = null, fromCache = false)
        val viewModel = viewModel()
        viewModel.onVinChange("WBADT43452G296706")
        viewModel.lookup()
        advanceUntilIdle()
        viewModel.openManual()
        advanceUntilIdle()

        viewModel.onTorqueChange("130")
        viewModel.onSourceNoteChange("manual")
        viewModel.saveManual()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.manualOpen)
        assertEquals(130, viewModel.state.value.spec?.boltTorqueNm)
        assertEquals("", viewModel.state.value.torqueInput)
        assertEquals("", viewModel.state.value.sourceNoteInput)
    }

    @Test
    fun `the manual form opens without a make and a model and waits for them`() = runTest(dispatcher) {
        repository.outcome = VinLookupOutcome.Resolved(
            vehicle = vehicle(make = null, model = null, decodedOnline = false),
            spec = null,
            fromCache = false,
        )
        val viewModel = viewModel()
        viewModel.onVinChange("WBADT43452G296706")
        viewModel.lookup()
        advanceUntilIdle()

        viewModel.openManual()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.manualOpen)
        assertEquals("", viewModel.state.value.makeInput)
        assertEquals("", viewModel.state.value.modelInput)
    }

    @Test
    fun `the form keeps the separate vehicle and wheel fields`() = runTest(dispatcher) {
        repository.outcome = VinLookupOutcome.Resolved(vehicle(), spec = null, fromCache = false)
        val viewModel = viewModel()
        viewModel.onVinChange("WBADT43452G296706")
        viewModel.lookup()
        advanceUntilIdle()

        viewModel.openManual()
        advanceUntilIdle()
        viewModel.onModelChange("525i Touring")
        viewModel.onYearChange("2003")
        viewModel.onBodyTypeChange(BodyType.ESTATE)
        viewModel.onFuelTypeChange(FuelType.DIESEL)
        viewModel.onTyreSizeChange(" 225/50 R17 98W ")
        viewModel.onBoltCountChange(5)
        viewModel.onTorqueChange("140")
        viewModel.onSourceNoteChange("Workshop journal, page 12")
        viewModel.saveManual()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.manualOpen.not())
        val draft = repository.savedDraft!!
        assertEquals("BMW", draft.make)
        assertEquals("525i Touring", draft.model)
        assertEquals(2003, draft.modelYear)
        assertEquals(BodyType.ESTATE, draft.bodyType)
        assertEquals(FuelType.DIESEL, draft.fuelType)
        assertEquals(" 225/50 R17 98W ", draft.tyreSize)
        assertEquals(5, draft.boltCount)
        assertEquals(140, draft.boltTorqueNm)
        assertEquals("Workshop journal, page 12", draft.sourceNote)
    }

    @Test
    fun `a lookup never overwrites a form the mechanic is filling in`() = runTest(dispatcher) {
        repository.outcome = VinLookupOutcome.Resolved(vehicle(), spec = null, fromCache = false)
        val viewModel = viewModel()
        viewModel.onVinChange("WBADT43452G296706")
        viewModel.lookup()
        advanceUntilIdle()
        viewModel.openManual()
        advanceUntilIdle()
        viewModel.onModelChange("E39")

        viewModel.lookup()
        advanceUntilIdle()

        assertEquals("E39", viewModel.state.value.modelInput)
        assertTrue(viewModel.state.value.manualOpen)
    }

    private fun parseVin(): Vin = (Vin.parse("WBADT43452G296706") as VinParseResult.Valid).vin

    private fun vehicle(
        make: String? = "BMW",
        model: String? = "525i",
        decodedOnline: Boolean = true,
    ) = VehicleData(
        vin = parseVin(),
        make = make,
        model = model,
        modelYear = 2002,
        vehicleType = "PASSENGER CAR",
        series = "5-Series",
        plantCountry = "GERMANY",
        wmiManufacturer = "BMW M GMBH",
        wmiCountry = "Germany",
        decodedOnline = decodedOnline,
        decodedAt = fixedNow,
    )

    private class FakeVehicleDataRepository : VehicleDataRepository {
        var outcome: VinLookupOutcome = VinLookupOutcome.InvalidVin(listOf(VinError.WRONG_LENGTH))
        var saveResult: WheelSpecSaveResult = WheelSpecSaveResult.Saved(
            WheelSpec(
                id = io.github.chicagoist.wmp.domain.vin.WheelSpecId.random(),
                make = "BMW",
                model = "525i",
                modelYear = 2002,
                bodyType = null,
                fuelType = null,
                tyreSize = null,
                boltCount = null,
                boltTorqueNm = 130,
                pressureFrontKpa = null,
                pressureRearKpa = null,
                sourceNote = "manual",
                sourceUrl = null,
                enteredAt = Instant.parse("2026-12-13T10:00:00Z"),
            ),
        )
        var savedDraft: WheelSpecDraft? = null
        var lookups = 0
            private set

        override suspend fun lookup(rawVin: String, now: Instant): VinLookupOutcome {
            lookups++
            return outcome
        }

        override suspend fun saveWheelSpec(
            draft: WheelSpecDraft,
            now: Instant,
        ): WheelSpecSaveResult {
            savedDraft = draft
            return saveResult
        }

        /** This screen shows one vehicle, so no value is observed by VIN list. */
        override fun observeWheelSpecs(vins: List<String>): Flow<Map<String, WheelSpec>> =
            flowOf(emptyMap())
    }
}
