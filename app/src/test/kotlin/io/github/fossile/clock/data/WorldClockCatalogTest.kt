package io.github.fossile.clock.data

import java.io.IOException
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class WorldClockCatalogTest {
    @Test
    fun `search ignores case and accents and distinguishes names by region or country`() {
        val catalog = parseWorldClockCatalog(
            sequenceOf(
                "1\tMontréal\tMontreal\tCA\tQuebec\tAmerica/Toronto",
                "2\tLondon\tLondon\tCA\tOntario\tAmerica/Toronto",
                "3\tLondon\tLondon\tGB\tEngland\tEurope/London",
                "4\tŁódź\tLodz\tPL\t\tEurope/Warsaw",
            ),
        )

        fun matches(query: String) = searchWorldClockCities(catalog, query, Locale.US).map { it.id }

        assertEquals(listOf("1"), matches(" MONTREAL  québec "))
        assertEquals(listOf("4"), matches("lodz"))
        assertEquals(listOf("2", "3"), matches("London"))
        assertEquals(listOf("2"), matches("London Canada"))
        assertEquals(listOf("3"), matches("England London"))
        assertEquals(emptyList<String>(), matches("not in the catalog"))
    }

    @Test
    fun `older devices use an available alias instead of falling back to GMT`() {
        val catalog = parseWorldClockCatalog(
            sequenceOf("1\tKyiv\tKyiv\tUA\t\tEurope/Kyiv", "2\tUnknown\tUnknown\tUA\t\tInvalid/Zone"),
            setOf("Europe/Kiev"),
        )

        assertEquals(listOf(ZoneId.of("Europe/Kiev")), catalog.map { it.zone })
    }

    @Test(expected = IOException::class)
    fun `duplicate city ids are rejected`() {
        val row = "1\tLondon\tLondon\tGB\tEngland\tEurope/London"
        parseWorldClockCatalog(sequenceOf(row, row))
    }
}
