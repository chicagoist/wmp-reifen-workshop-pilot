package io.github.chicagoist.wmp.data.vin

/** One WMI row of the bundled cut, with the names of the referenced tables resolved. */
data class VinWmiRow(
    val wmi: String,
    val manufacturerName: String,
    val manufacturerCommonName: String?,
    val countryName: String?,
    val vehicleType: String?,
)

/**
 * Reads the four CSV files of the bundled `vin_cut` dump.
 *
 * The files are the vendor's own export and are used unmodified, so the origin
 * of every row stays auditable. The CSV reader understands quoted cells, which
 * the dump uses for every field.
 */
object VinCutParser {

    private data class Manufacturer(val name: String, val commonName: String?)

    fun parse(
        wmiCsv: String,
        manufacturerCsv: String,
        countriesCsv: String,
        vehicleTypesCsv: String,
    ): List<VinWmiRow> {
        val manufacturers = readCsv(manufacturerCsv).associate { row ->
            row.first() to Manufacturer(
                name = row.getOrNull(1).orEmpty(),
                commonName = row.getOrNull(2)?.takeUnless { it.isEmpty() },
            )
        }
        val countries = readCsv(countriesCsv).associate { it.first() to it.getOrNull(1).orEmpty() }
        val vehicleTypes = readCsv(vehicleTypesCsv).associate { it.first() to it.getOrNull(1).orEmpty() }

        return readCsv(wmiCsv).mapNotNull { row ->
            val wmi = row.getOrNull(1).orEmpty().trim().uppercase()
            if (wmi.isEmpty()) return@mapNotNull null
            val manufacturer = manufacturers[row.getOrNull(2)] ?: return@mapNotNull null
            VinWmiRow(
                wmi = wmi,
                manufacturerName = manufacturer.name,
                manufacturerCommonName = manufacturer.commonName,
                countryName = countries[row.getOrNull(4)],
                vehicleType = vehicleTypes[row.getOrNull(3)],
            )
        }
    }

    private fun readCsv(csv: String): List<List<String>> = csv
        .lineSequence()
        .filter { it.isNotBlank() }
        .map { splitCsvLine(it) }
        .filter { it.isNotEmpty() }
        .toList()

    private fun splitCsvLine(line: String): List<String> {
        val cells = mutableListOf<String>()
        val current = StringBuilder()
        var quoted = false
        for (character in line) {
            when {
                character == '"' -> quoted = !quoted
                character == ',' && !quoted -> {
                    cells += current.toString()
                    current.clear()
                }

                else -> current.append(character)
            }
        }
        cells += current.toString()
        return cells.map { it.trim() }
    }
}
