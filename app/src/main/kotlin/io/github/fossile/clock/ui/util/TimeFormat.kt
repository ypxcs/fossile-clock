package io.github.fossile.clock.ui.util

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Returns a `(hour, minute) -> String` formatter that honours the user's 12/24-hour
 * preference, falling back to the system setting when [use24HourFormat] is null.
 */
@Composable
fun rememberTimeFormatter(use24HourFormat: Boolean?): (hour: Int, minute: Int) -> String {
    val context = LocalContext.current
    // LocalConfiguration is observable, so the formatter follows locale changes.
    val locale = LocalConfiguration.current.locales[0]
    val is24Hour = use24HourFormat ?: DateFormat.is24HourFormat(context)
    return remember(is24Hour, locale) {
        val formatter = DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", locale)
        val format: (Int, Int) -> String = { hour, minute ->
            LocalTime.of(hour, minute).format(formatter)
        }
        format
    }
}
