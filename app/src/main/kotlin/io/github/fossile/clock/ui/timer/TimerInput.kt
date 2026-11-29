package io.github.fossile.clock.ui.timer

/**
 * The three duration fields of the timer setup, as typed. Kept as strings so a field
 * can be empty mid-edit; [durationMillis] is the value to actually start from.
 */
internal data class TimerInputs(
    val hours: String = "",
    val minutes: String = "",
    val seconds: String = "",
) {
    val durationMillis: Long get() = parseTimerDuration(hours, minutes, seconds)

    val canStart: Boolean get() = durationMillis > 0L
}

private const val MAX_HOURS = 99L

/**
 * Cleans one duration field: digits only, at most two of them, no leading zeros. An
 * all-zero entry collapses to empty so the field does not sit on a "0".
 */
internal fun sanitizeTimerUnit(raw: String): String =
    raw.filter(Char::isDigit).take(2).trimStart('0')

/**
 * Combines the three fields into milliseconds, clamping minutes and seconds to 0..59
 * and hours to 0..99 so an out-of-range entry can never produce a nonsensical timer.
 */
internal fun parseTimerDuration(hours: String, minutes: String, seconds: String): Long {
    val h = (hours.toLongOrNull() ?: 0L).coerceIn(0L, MAX_HOURS)
    val m = (minutes.toLongOrNull() ?: 0L).coerceIn(0L, 59L)
    val s = (seconds.toLongOrNull() ?: 0L).coerceIn(0L, 59L)
    return ((h * 3600L) + (m * 60L) + s) * 1000L
}
