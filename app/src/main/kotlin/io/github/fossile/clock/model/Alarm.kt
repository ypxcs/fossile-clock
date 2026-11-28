package io.github.fossile.clock.model

/**
 * Domain representation of an alarm, independent of how it is stored.
 *
 * [vibrate], [ringtoneUri] and [snoozeMinutes] are persisted from the start even
 * though the current UI does not expose them yet, so the ringing phases can use
 * them without a database migration.
 */
data class Alarm(
    val id: Long = NO_ID,
    val hour: Int,
    val minute: Int,
    val days: DaysOfWeek = DaysOfWeek(DaysOfWeek.NONE),
    val label: String = "",
    val enabled: Boolean = true,
    val vibrate: Boolean = true,
    val ringtoneUri: String? = null,
    val snoozeMinutes: Int = DEFAULT_SNOOZE_MINUTES,
) {
    companion object {
        /** Sentinel id for an alarm that has not been persisted yet. */
        const val NO_ID = 0L

        const val DEFAULT_SNOOZE_MINUTES = 10
    }
}
