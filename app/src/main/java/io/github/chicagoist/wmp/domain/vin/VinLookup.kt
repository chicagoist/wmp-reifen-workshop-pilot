package io.github.chicagoist.wmp.domain.vin

/**
 * The outcome of asking the app about one VIN.
 *
 * [Resolved] carries a [problem] when the vehicle data came from the bundled
 * list only because vPIC was not reachable; the screen shows that sentence
 * next to the data instead of pretending the answer is complete.
 */
sealed interface VinLookupOutcome {
    data class InvalidVin(val errors: List<VinError>) : VinLookupOutcome

    data class Resolved(
        val vehicle: VehicleData,
        val spec: WheelSpec?,
        val fromCache: Boolean,
        val problem: String? = null,
    ) : VinLookupOutcome

    data class Unresolved(val vin: Vin, val reason: String) : VinLookupOutcome
}
