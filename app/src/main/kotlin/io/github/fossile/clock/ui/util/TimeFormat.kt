package io.github.fossile.clock.ui.util

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.fossile.clock.ui.theme.LocalAppPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.TimeZone

internal fun appTimeFormat(context: Context, use24HourFormat: Boolean?): java.text.DateFormat {
    if (use24HourFormat == null) return DateFormat.getTimeFormat(context)
    val locale = context.resources.configuration.locales[0]
    val pattern = DateFormat.getBestDateTimePattern(locale, if (use24HourFormat) "Hm" else "hm")
    return SimpleDateFormat(pattern, locale)
}

@Composable
internal fun rememberAppUses24Hour(): Boolean {
    LocalAppPreferences.current.use24HourFormat?.let { return it }
    val context = LocalContext.current
    val locales = LocalConfiguration.current.locales
    var use24Hour by remember(context, locales) { mutableStateOf(DateFormat.is24HourFormat(context)) }
    LifecycleStartEffect(context, locales) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                use24Hour = DateFormat.is24HourFormat(context)
            }
        }
        context.contentResolver.registerContentObserver(
            Settings.System.getUriFor(Settings.System.TIME_12_24), false, observer,
        )
        use24Hour = DateFormat.is24HourFormat(context)
        onStopOrDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    return use24Hour
}

@Composable
internal fun rememberTimeFormatter(): (hour: Int, minute: Int) -> String {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val is24Hour = rememberAppUses24Hour()
    return remember(context, is24Hour, locale) {
        // An alarm is a time of day, not an instant in the device time zone.
        val formatter = appTimeFormat(context, is24Hour).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val format: (Int, Int) -> String = { hour, minute -> formatter.format(Date((hour * 60L + minute) * 60_000)) }
        format
    }
}
