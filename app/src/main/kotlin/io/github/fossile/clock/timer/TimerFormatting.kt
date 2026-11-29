package io.github.fossile.clock.timer

/**
 * Formats a countdown duration as `M:SS`, or `H:MM:SS` once it is an hour or longer.
 *
 * Seconds round up, so a freshly started 30-second timer reads `0:30` and only shows
 * `0:00` once the time has genuinely elapsed.
 */
fun formatTimerDuration(millis: Long): String {
    val totalSeconds = (millis.coerceAtLeast(0L) + 999L) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "$hours:${minutes.twoDigits()}:${seconds.twoDigits()}"
    } else {
        "$minutes:${seconds.twoDigits()}"
    }
}

private fun Long.twoDigits(): String = if (this < 10L) "0$this" else toString()
