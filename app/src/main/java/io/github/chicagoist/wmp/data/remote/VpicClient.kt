package io.github.chicagoist.wmp.data.remote

import io.github.chicagoist.wmp.domain.vin.Vin
import io.github.chicagoist.wmp.domain.vin.VinDecodeAttempt
import io.github.chicagoist.wmp.domain.vin.VinDecoder
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The one remote call the owner authorized for the pilot: NHTSA vPIC, a free
 * public service of the US National Highway Traffic Safety Administration.
 *
 * The service is free and needs no key. It returns the manufacturer, the
 * model, the model year, the body type and about 150 further fields — but no
 * wheel bolt torque and no tyre pressure, which is why those two numbers come
 * from the manual entry path.
 *
 * A single GET does not justify Retrofit and OkHttp, so plain
 * `HttpURLConnection` is used. Every failure becomes
 * [VinDecodeAttempt.Unavailable] with a sentence a mechanic can read.
 */
class VpicClient(
    private val baseUrl: String = DEFAULT_BASE_URL,
) : VinDecoder {

    override suspend fun decode(vin: Vin): VinDecodeAttempt = withContext(Dispatchers.IO) {
        val connection = try {
            URL("$baseUrl/DecodeVinValuesExtended/${vin.value}?format=json")
                .openConnection() as HttpURLConnection
        } catch (error: IOException) {
            return@withContext VinDecodeAttempt.Unavailable(
                "The vPIC address is not usable: ${error.message ?: "unknown error"}.",
            )
        }

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.setRequestProperty("Accept", "application/json")

            val status = connection.responseCode
            if (status !in 200..299) {
                return@withContext VinDecodeAttempt.Unavailable("vPIC answered HTTP $status.")
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val decoded = runCatching { VpicParser.parse(body) }.getOrNull()
                ?: return@withContext VinDecodeAttempt.Unavailable(
                    "The vPIC answer is not readable.",
                )
            VinDecodeAttempt.Decoded(decoded)
        } catch (error: IOException) {
            VinDecodeAttempt.Unavailable(
                "No answer from vPIC: ${error.message ?: "network error"}.",
            )
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://vpic.nhtsa.dot.gov/api/vehicles"
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 15_000
    }
}
