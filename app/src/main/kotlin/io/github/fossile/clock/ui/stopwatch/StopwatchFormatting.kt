package io.github.fossile.clock.ui.stopwatch

import java.util.Locale

internal fun formatStopwatchDuration(millis: Long, locale: Locale): String {
    val hours = millis / 3_600_000
    val minutes = millis / 60_000 % 60
    val seconds = millis / 1_000 % 60
    val hundredths = millis / 10 % 100
    return if (hours == 0L) {
        String.format(locale, "%02d:%02d.%02d", minutes, seconds, hundredths)
    } else {
        String.format(locale, "%d:%02d:%02d.%02d", hours, minutes, seconds, hundredths)
    }
}
