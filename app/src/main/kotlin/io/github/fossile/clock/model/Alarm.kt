package io.github.fossile.clock.model

/**
 * Domain representation of an alarm, independent of how it is stored.
 *
 * [ringtoneUri] holds the persisted form of an [AlarmSound]: `null` for the device's
 * default alarm sound, [AlarmSound.SILENT] for a silent alarm, otherwise a content
 * URI. Use [AlarmSound.fromStored] instead of interpreting the string directly.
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
