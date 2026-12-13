package io.github.chicagoist.wmp.domain.vin

/**
 * The remote decoder contract.
 *
 * The domain knows that *some* decoder can be asked about a VIN; it does not
 * know NHTSA, HTTP or JSON. Failures are values, not exceptions: the pilot must
 * stay usable in a workshop without a network.
 */
interface VinDecoder {
    suspend fun decode(vin: Vin): VinDecodeAttempt
}

data class DecodedVehicle(
    val make: String?,
    val model: String?,
    val modelYear: Int?,
    val vehicleType: String?,
    val series: String?,
    val plantCountry: String?,
    val hints: List<String> = emptyList(),
)

sealed interface VinDecodeAttempt {
    data class Decoded(val vehicle: DecodedVehicle) : VinDecodeAttempt

    /** No answer: offline, timeout, HTTP error or an answer that cannot be read. */
    data class Unavailable(val reason: String) : VinDecodeAttempt
}
