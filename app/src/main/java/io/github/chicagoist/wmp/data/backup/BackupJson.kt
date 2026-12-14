package io.github.chicagoist.wmp.data.backup

import io.github.chicagoist.wmp.data.local.WMP_SCHEMA_VERSION
import io.github.chicagoist.wmp.domain.backup.BackupBundle
import io.github.chicagoist.wmp.domain.backup.BackupFormatException
import io.github.chicagoist.wmp.domain.model.Customer
import io.github.chicagoist.wmp.domain.model.CustomerId
import io.github.chicagoist.wmp.domain.model.Vehicle
import io.github.chicagoist.wmp.domain.model.VehicleId
import io.github.chicagoist.wmp.domain.vin.BodyType
import io.github.chicagoist.wmp.domain.vin.FuelType
import io.github.chicagoist.wmp.domain.vin.VehicleData
import io.github.chicagoist.wmp.domain.vin.Vin
import io.github.chicagoist.wmp.domain.vin.VinParseResult
import io.github.chicagoist.wmp.domain.vin.WheelSpec
import io.github.chicagoist.wmp.domain.vin.WheelSpecId
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.UUID
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * The interchange format of a backup.
 *
 * A hand-written codec is used instead of `@Serializable` because the project
 * does not apply the Kotlin serialization compiler plugin: the vPIC parser
 * already reads a JSON tree with the runtime only. The format is explicit, so a
 * file can be read in a text editor and checked by a test.
 *
 * The `schemaVersion` records the Room schema the file was written from. A file
 * from a newer app is refused instead of being imported with missing fields.
 */
object BackupJson {

    const val FORMAT = "wmp-backup"
    const val FORMAT_VERSION = 1

    private val pretty = Json { prettyPrint = true }

    fun encode(bundle: BackupBundle): String {
        val root = buildJsonObject {
            put("format", FORMAT)
            put("formatVersion", FORMAT_VERSION)
            put("schemaVersion", WMP_SCHEMA_VERSION)
            put("writtenAt", bundle.writtenAt.toString())
            put("customers", bundle.customers.customersJson())
            put("vehicles", bundle.vehicles.vehiclesJson())
            put("vinCache", bundle.vinCache.vinCacheJson())
            put("wheelSpecs", bundle.wheelSpecs.wheelSpecsJson())
        }
        return pretty.encodeToString(JsonElement.serializer(), root)
    }

    fun decode(text: String): BackupBundle {
        val root = try {
            Json.parseToJsonElement(text).jsonObject
        } catch (error: Exception) {
            throw BackupFormatException("The file is not readable JSON: ${error.message ?: "unknown error"}.")
        }

        val format = root.requiredString("format")
        if (format != FORMAT) {
            throw BackupFormatException("This is not a WMP backup file (format \"$format\").")
        }
        val formatVersion = root.requiredInt("formatVersion")
        if (formatVersion != FORMAT_VERSION) {
            throw BackupFormatException(
                "The file uses backup format $formatVersion. This app reads format $FORMAT_VERSION.",
            )
        }
        val schemaVersion = root.requiredInt("schemaVersion")
        if (schemaVersion > WMP_SCHEMA_VERSION) {
            throw BackupFormatException(
                "The file comes from a newer app (database $schemaVersion). " +
                    "Update the app before you import it.",
            )
        }

        val writtenAt = root.instant("writtenAt")
        val customers = root.entries("customers").map { it.customer() }
        val vehicles = root.entries("vehicles").map { it.vehicle() }
        val vinCache = root.entries("vinCache").map { it.vinCache() }
        val wheelSpecs = root.entries("wheelSpecs").map { it.wheelSpec() }

        requireUnique(customers.map { it.id.value }, "customer")
        requireUnique(vehicles.map { it.id.value }, "vehicle")
        // Two vehicles may share a VIN in the app, so the file may hold them too.
        // Refusing that would block the import of the app's own export.
        requireUnique(wheelSpecs.map { it.id.value }, "wheel value")

        return BackupBundle(
            writtenAt = writtenAt,
            customers = customers,
            vehicles = vehicles,
            vinCache = vinCache,
            wheelSpecs = wheelSpecs,
        )
    }

    private fun JsonObject.entries(key: String): List<JsonObject> =
        (this[key] as? JsonArray)?.map { element ->
            element as? JsonObject
                ?: throw BackupFormatException("A row in \"$key\" is not an object.")
        } ?: throw BackupFormatException("The file has no \"$key\" list.")

    private fun JsonObject.customer(): Customer = Customer(
        id = CustomerId(uuid("id")),
        displayName = requiredString("displayName"),
        notes = nullableString("notes"),
        createdAt = instant("createdAt"),
        updatedAt = instant("updatedAt"),
    )

    private fun JsonObject.vehicle(): Vehicle = Vehicle(
        id = VehicleId(uuid("id")),
        customerId = nullableString("customerId")?.let { CustomerId(uuidOf(it, "customerId")) },
        description = requiredString("description"),
        registrationPlate = nullableString("registrationPlate"),
        vin = nullableString("vin")?.let { raw ->
            when (val parsed = Vin.parse(raw)) {
                is VinParseResult.Valid -> parsed.vin
                is VinParseResult.Invalid ->
                    throw BackupFormatException("The file has an invalid VIN: \"$raw\".")
            }
        },
        createdAt = instant("createdAt"),
        updatedAt = instant("updatedAt"),
    )

    private fun JsonObject.vinCache(): VehicleData {
        val rawVin = requiredString("vin")
        val vin = when (val parsed = Vin.parse(rawVin)) {
            is VinParseResult.Valid -> parsed.vin
            is VinParseResult.Invalid ->
                throw BackupFormatException("The cache has an invalid VIN: \"$rawVin\".")
        }
        return VehicleData(
            vin = vin,
            make = nullableString("make"),
            model = nullableString("model"),
            modelYear = nullableInt("modelYear"),
            vehicleType = nullableString("vehicleType"),
            series = nullableString("series"),
            plantCountry = nullableString("plantCountry"),
            wmiManufacturer = nullableString("wmiManufacturer"),
            wmiCountry = nullableString("wmiCountry"),
            decodedOnline = true,
            decodedAt = instant("decodedAt"),
        )
    }

    private fun JsonObject.wheelSpec(): WheelSpec = WheelSpec(
        id = WheelSpecId(uuid("id")),
        make = requiredString("make"),
        model = requiredString("model"),
        modelYear = nullableInt("modelYear"),
        bodyType = nullableString("bodyType")?.let { name ->
            BodyType.entries.firstOrNull { it.name == name }
        },
        fuelType = nullableString("fuelType")?.let { name ->
            FuelType.entries.firstOrNull { it.name == name }
        },
        tyreSize = nullableString("tyreSize"),
        boltCount = nullableInt("boltCount"),
        boltTorqueNm = nullableInt("boltTorqueNm"),
        pressureFrontKpa = nullableInt("pressureFrontKpa"),
        pressureRearKpa = nullableInt("pressureRearKpa"),
        sourceNote = requiredString("sourceNote"),
        sourceUrl = nullableString("sourceUrl"),
        enteredAt = instant("enteredAt"),
    )

    private fun List<Customer>.customersJson(): JsonArray = buildJsonArray {
        this@customersJson.forEach { customer ->
            add(
                buildJsonObject {
                    put("id", customer.id.value.toString())
                    put("displayName", customer.displayName)
                    putNullable("notes", customer.notes)
                    put("createdAt", customer.createdAt.toString())
                    put("updatedAt", customer.updatedAt.toString())
                },
            )
        }
    }

    private fun List<Vehicle>.vehiclesJson(): JsonArray = buildJsonArray {
        this@vehiclesJson.forEach { vehicle ->
            add(
                buildJsonObject {
                    put("id", vehicle.id.value.toString())
                    putNullable("customerId", vehicle.customerId?.value?.toString())
                    put("description", vehicle.description)
                    putNullable("registrationPlate", vehicle.registrationPlate)
                    putNullable("vin", vehicle.vin?.value)
                    put("createdAt", vehicle.createdAt.toString())
                    put("updatedAt", vehicle.updatedAt.toString())
                },
            )
        }
    }

    private fun List<VehicleData>.vinCacheJson(): JsonArray = buildJsonArray {
        this@vinCacheJson.forEach { data ->
            add(
                buildJsonObject {
                    put("vin", data.vin.value)
                    putNullable("make", data.make)
                    putNullable("model", data.model)
                    putNullable("modelYear", data.modelYear)
                    putNullable("vehicleType", data.vehicleType)
                    putNullable("series", data.series)
                    putNullable("plantCountry", data.plantCountry)
                    putNullable("wmiManufacturer", data.wmiManufacturer)
                    putNullable("wmiCountry", data.wmiCountry)
                    put("decodedAt", data.decodedAt.toString())
                },
            )
        }
    }

    private fun List<WheelSpec>.wheelSpecsJson(): JsonArray = buildJsonArray {
        this@wheelSpecsJson.forEach { spec ->
            add(
                buildJsonObject {
                    put("id", spec.id.value.toString())
                    put("make", spec.make)
                    put("model", spec.model)
                    putNullable("modelYear", spec.modelYear)
                    putNullable("bodyType", spec.bodyType?.name)
                    putNullable("fuelType", spec.fuelType?.name)
                    putNullable("tyreSize", spec.tyreSize)
                    putNullable("boltCount", spec.boltCount)
                    putNullable("boltTorqueNm", spec.boltTorqueNm)
                    putNullable("pressureFrontKpa", spec.pressureFrontKpa)
                    putNullable("pressureRearKpa", spec.pressureRearKpa)
                    put("sourceNote", spec.sourceNote)
                    putNullable("sourceUrl", spec.sourceUrl)
                    put("enteredAt", spec.enteredAt.toString())
                },
            )
        }
    }

    private fun kotlinx.serialization.json.JsonObjectBuilder.putNullable(key: String, value: String?) {
        put(key, value?.let { JsonPrimitive(it) } ?: JsonNull)
    }

    private fun kotlinx.serialization.json.JsonObjectBuilder.putNullable(key: String, value: Int?) {
        put(key, value?.let { JsonPrimitive(it) } ?: JsonNull)
    }

    private fun JsonObject.requiredString(key: String): String =
        nullableString(key) ?: throw BackupFormatException("The file has no \"$key\".")

    private fun JsonObject.nullableString(key: String): String? =
        this[key]?.jsonPrimitive?.contentOrNull?.takeUnless { it.isBlank() }

    private fun JsonObject.nullableInt(key: String): Int? {
        val raw = nullableString(key) ?: return null
        return raw.toIntOrNull() ?: throw BackupFormatException("\"$key\" is not a number: $raw")
    }

    private fun JsonObject.requiredInt(key: String): Int =
        nullableInt(key) ?: throw BackupFormatException("The file has no \"$key\".")

    private fun JsonObject.instant(key: String): Instant {
        val raw = requiredString(key)
        return try {
            Instant.parse(raw)
        } catch (error: DateTimeParseException) {
            throw BackupFormatException("\"$key\" is not a UTC timestamp: $raw")
        }
    }

    private fun JsonObject.uuid(key: String): UUID = uuidOf(requiredString(key), key)

    private fun uuidOf(raw: String, key: String): UUID = try {
        UUID.fromString(raw)
    } catch (error: IllegalArgumentException) {
        throw BackupFormatException("\"$key\" is not an identifier: $raw")
    }

    private fun requireUnique(values: List<*>, what: String) {
        val duplicate = values.groupingBy { it.toString() }.eachCount().entries
            .firstOrNull { it.value > 1 }
            ?: return
        throw BackupFormatException("The file has two rows with the same $what: ${duplicate.key}.")
    }
}
