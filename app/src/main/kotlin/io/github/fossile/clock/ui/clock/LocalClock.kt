package io.github.fossile.clock.ui.clock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.fossile.clock.data.WorldClockCity
import io.github.fossile.clock.ui.theme.LocalAppPreferences
import io.github.fossile.clock.ui.util.appTimeFormat
import java.text.DateFormat as JavaDateFormat
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.TimeZone

internal data class LocalClockReading(val time: String, val date: String)
internal data class CityClockReading(val time: String, val dayDifference: Int)
internal data class WorldClockReading(
    val local: LocalClockReading,
    val cities: Map<String, CityClockReading>,
)

internal fun readWorldClock(
    context: Context,
    cities: List<WorldClockCity>,
    nowMillis: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
    use24HourFormat: Boolean? = null,
): WorldClockReading {
    val instant = Date(nowMillis)
    val locale = context.resources.configuration.locales[0]
    val time = appTimeFormat(context, use24HourFormat).apply { this.timeZone = timeZone }
    val date = JavaDateFormat.getDateInstance(JavaDateFormat.FULL, locale).apply {
        this.timeZone = timeZone
    }
    val local = LocalClockReading(time.format(instant), date.format(instant))
    val timestamp = Instant.ofEpochMilli(nowMillis)
    val localDate = timestamp.atZone(timeZone.toZoneId()).toLocalDate()
    val cityReadings = cities.associate { city ->
        time.timeZone = TimeZone.getTimeZone(city.zone.id)
        val cityDate = timestamp.atZone(city.zone).toLocalDate()
        city.id to CityClockReading(
            time.format(instant),
            ChronoUnit.DAYS.between(localDate, cityDate).toInt(),
        )
    }
    return WorldClockReading(local, cityReadings)
}

@Composable
internal fun rememberWorldClock(cities: List<WorldClockCity>): WorldClockReading {
    val context = LocalContext.current
    val locales = LocalConfiguration.current.locales
    val use24HourFormat = LocalAppPreferences.current.use24HourFormat
    var reading by remember(context, locales, cities, use24HourFormat) {
        mutableStateOf(readWorldClock(context, cities, use24HourFormat = use24HourFormat))
    }

    LifecycleStartEffect(context, locales, cities, use24HourFormat) {
        fun refresh() {
            reading = readWorldClock(context, cities, use24HourFormat = use24HourFormat)
        }

        val clockChanges = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = refresh()
        }
        val timeFormatChanges = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = refresh()
        }
        val actions = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, clockChanges, actions, ContextCompat.RECEIVER_NOT_EXPORTED)
        context.contentResolver.registerContentObserver(
            Settings.System.getUriFor(Settings.System.TIME_12_24),
            false,
            timeFormatChanges,
        )
        // Re-read after attaching so changes while the screen was stopped aren't missed.
        refresh()

        onStopOrDispose {
            context.contentResolver.unregisterContentObserver(timeFormatChanges)
            context.unregisterReceiver(clockChanges)
        }
    }
    return reading
}
