package io.github.fossile.clock.ui.clock

import android.content.Context
import android.content.res.Configuration
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import io.github.fossile.clock.data.WorldClockCity
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LocalClockTest {

    @Test
    fun `reads the current system time format without displaying seconds`() {
        val context = contextFor(Locale.US)
        val instant = "2026-12-02T17:04:52Z"

        Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, "12")
        val twelveHourReading = read(context, instant)
        assertEquals("5:04 PM", twelveHourReading.time.replace('\u202f', ' ').replace('\u00a0', ' '))

        Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, "24")
        assertEquals("17:04", read(context, instant).time)
    }

    @Test
    fun `app format overrides the system for both local time and saved cities`() {
        val context = contextFor(Locale.US)
        val city = city("new-york", "America/New_York")
        val instant = Instant.parse("2026-12-02T17:04:52Z").toEpochMilli()
        val zone = TimeZone.getTimeZone("UTC")

        Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, "12")
        val military = readWorldClock(context, listOf(city), instant, zone, use24HourFormat = true)
        assertEquals("17:04", military.local.time)
        assertEquals("12:04", military.cities[city.id]?.time)

        Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, "24")
        val twelveHour = readWorldClock(context, listOf(city), instant, zone, use24HourFormat = false)
        assertEquals("5:04 PM", twelveHour.local.time.replace('\u202f', ' ').replace('\u00a0', ' '))
        assertEquals("12:04 PM", twelveHour.cities.getValue(city.id).time.replace('\u202f', ' ').replace('\u00a0', ' '))
    }

    @Test
    fun `uses the screen locale for the date and the default time format`() {
        val context = contextFor(Locale.FRANCE)
        Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, null)

        assertEquals(
            LocalClockReading("17:04", "mercredi 2 décembre 2026"),
            read(context, "2026-12-02T17:04:52Z"),
        )
    }

    @Test
    fun `displays the next date at local midnight rather than UTC midnight`() {
        val context = contextFor(Locale.US)
        Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, "24")
        val zone = "America/Los_Angeles"

        assertEquals(
            LocalClockReading("23:59", "Tuesday, December 1, 2026"),
            read(context, "2026-12-02T07:59:59Z", zone),
        )
        assertEquals(
            LocalClockReading("00:00", "Wednesday, December 2, 2026"),
            read(context, "2026-12-02T08:00:00Z", zone),
        )
    }

    @Test
    fun `city times share the system format and account for daylight saving and half-hour offsets`() {
        val context = contextFor(Locale.US)
        Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, "24")
        val cities = listOf(city("new-york", "America/New_York"), city("adelaide", "Australia/Adelaide"))
        val winter = world(context, cities, "2026-01-01T18:00:00Z")
        val summer = world(context, cities, "2026-07-01T18:00:00Z")

        assertEquals(CityClockReading("13:00", 0), winter.cities["new-york"])
        assertEquals(CityClockReading("04:30", 1), winter.cities["adelaide"])
        assertEquals(CityClockReading("14:00", 0), summer.cities["new-york"])
        assertEquals(CityClockReading("03:30", 1), summer.cities["adelaide"])
    }

    @Test
    fun `city date difference is relative to the device date across the date line`() {
        val context = contextFor(Locale.US)
        Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, "24")
        val cities = listOf(city("honolulu", "Pacific/Honolulu"), city("kiritimati", "Pacific/Kiritimati"))
        val instant = "2026-01-01T10:30:00Z"

        val east = world(context, cities, instant, "Pacific/Kiritimati")
        assertEquals(CityClockReading("00:30", -1), east.cities["honolulu"])
        assertEquals(CityClockReading("00:30", 0), east.cities["kiritimati"])
        val west = world(context, cities, instant, "Pacific/Honolulu")
        assertEquals(CityClockReading("00:30", 1), west.cities["kiritimati"])
    }

    private fun contextFor(locale: Locale): Context {
        val application = ApplicationProvider.getApplicationContext<Context>()
        val configuration = Configuration(application.resources.configuration).apply { setLocale(locale) }
        return application.createConfigurationContext(configuration)
    }

    private fun read(context: Context, instant: String, zone: String = "UTC"): LocalClockReading =
        world(context, emptyList(), instant, zone).local

    private fun world(
        context: Context,
        cities: List<WorldClockCity>,
        instant: String,
        localZone: String = "UTC",
    ): WorldClockReading = readWorldClock(
        context, cities, Instant.parse(instant).toEpochMilli(), TimeZone.getTimeZone(localZone),
    )

    private fun city(id: String, zone: String) = WorldClockCity(id, id, id, "US", "", ZoneId.of(zone))
}
