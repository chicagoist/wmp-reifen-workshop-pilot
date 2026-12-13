package io.github.chicagoist.wmp.domain.repository

import io.github.chicagoist.wmp.domain.vin.VinLookupOutcome
import io.github.chicagoist.wmp.domain.vin.WheelSpecDraft
import io.github.chicagoist.wmp.domain.vin.WheelSpecSaveResult
import java.time.Instant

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
}
