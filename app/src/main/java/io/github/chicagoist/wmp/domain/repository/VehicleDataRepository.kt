package io.github.chicagoist.wmp.domain.repository

import io.github.chicagoist.wmp.domain.vin.VinLookupOutcome
import io.github.chicagoist.wmp.domain.vin.WheelSpec
import io.github.chicagoist.wmp.domain.vin.WheelSpecDraft
import io.github.chicagoist.wmp.domain.vin.WheelSpecSaveResult
import java.time.Instant
import kotlinx.coroutines.flow.Flow

/**
 * Vehicle data by VIN, with a local cache in front of the one authorized
 * remote source.
 *
 * `now` is passed in by the caller, as everywhere else in this project, so the
 * stored timestamps are explicit and testable.
 */
interface VehicleDataRepository {
    suspend fun lookup(rawVin: String, now: Instant): VinLookupOutcome

    suspend fun saveWheelSpec(draft: WheelSpecDraft, now: Instant): WheelSpecSaveResult

    /**
     * The stored wheel values of these VINs, keyed by VIN and kept up to date.
     *
     * A VIN without a cached decode or without a stored value is simply absent
     * from the map: the caller shows "no values yet" instead of a zero. The
     * flow emits again when a value is added on the vehicle data screen.
     */
    fun observeWheelSpecs(vins: List<String>): Flow<Map<String, WheelSpec>>
}
