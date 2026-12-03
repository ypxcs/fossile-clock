package io.github.fossile.clock.data

import java.io.IOException
import java.text.Normalizer
import java.time.ZoneId
import java.util.Locale

internal data class WorldClockCity(
    val id: String,
    val name: String,
    val asciiName: String,
    val countryCode: String,
    val region: String,
    val zone: ZoneId,
) {
    fun countryName(locale: Locale): String =
        Locale.Builder().setRegion(countryCode).build().getDisplayCountry(locale)
}

private val legacyZoneNames = mapOf("Europe/Kyiv" to "Europe/Kiev")
private val isoCountryCode = Regex("[A-Z]{2}")

/** Reads the bundled GeoNames subset and skips zones unavailable in the device's tzdata. */
internal fun parseWorldClockCatalog(
    lines: Sequence<String>,
    supportedZones: Set<String> = ZoneId.getAvailableZoneIds(),
): List<WorldClockCity> {
    val ids = mutableSetOf<String>()
    return lines.filter { it.isNotBlank() }.mapNotNull { line ->
        val fields = line.split('\t')
        if (fields.size != 6) throw IOException("Invalid world clock catalog row")
        val (id, name, asciiName, countryCode, region) = fields
        if (
            id.toLongOrNull()?.let { it > 0 } != true || !ids.add(id) || name.isBlank() ||
            !countryCode.matches(isoCountryCode)
        ) {
            throw IOException("Invalid world clock catalog city")
        }
        val zoneName = fields[5]
        val supportedName = zoneName.takeIf { it in supportedZones }
            ?: legacyZoneNames[zoneName]?.takeIf { it in supportedZones }
            ?: return@mapNotNull null
        WorldClockCity(id, name, asciiName, countryCode, region, ZoneId.of(supportedName))
    }.sortedBy { it.name.searchKey() }.toList()
        .ifEmpty { throw IOException("World clock catalog is empty") }
}

internal fun searchWorldClockCities(
    cities: List<WorldClockCity>,
    query: String,
    locale: Locale,
): List<WorldClockCity> {
    val terms = query.searchKey().trim().split(querySpaces).filter(String::isNotEmpty)
    if (terms.isEmpty()) return cities
    return cities.filter { city ->
        val text = "${city.name} ${city.asciiName} ${city.region} ${city.countryName(locale)}".searchKey()
        terms.all { it in text }
    }
}

private val querySpaces = Regex("\\s+")
private val diacritics = Regex("\\p{M}+")

private fun String.searchKey(): String =
    Normalizer.normalize(lowercase(Locale.ROOT), Normalizer.Form.NFKD).replace(diacritics, "")
