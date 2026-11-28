package io.github.fossile.clock.alarm

import io.github.fossile.clock.model.Alarm
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * Works out the next wall-clock instant an alarm should fire.
 *
 * Kept free of Android types so the timing rules (including daylight-saving
 * transitions) can be unit tested directly.
 *
 * Ambiguous and non-existent local times (the two daylight-saving edge cases) are
 * always resolved the way [ZonedDateTime.of] does: an alarm inside the repeated hour
 * fires at its first occurrence, and an alarm inside the skipped hour fires just
 * after the gap. Both the one-shot and repeating paths share this rule.
 */
object NextAlarmCalculator {

    /**
     * The next instant strictly after [now] at which [alarm] should fire, or null
     * when the alarm is disabled.
     *
     * A repeating alarm uses its day set. A one-shot alarm (no selected days) fires
     * at the next occurrence of its time, rolling over to tomorrow once that time
     * has passed.
     */
    fun nextTrigger(alarm: Alarm, now: ZonedDateTime): ZonedDateTime? {
        if (!alarm.enabled) return null

        val time = LocalTime.of(alarm.hour, alarm.minute)

        if (!alarm.days.isRepeating) {
            return nextOccurrenceTodayOrTomorrow(time, now)
        }

        // Search today plus the following seven days so a single weekday is found
        // even when today's slot has already passed.
        val today = now.toLocalDate()
        for (dayOffset in 0..7) {
            val date = today.plusDays(dayOffset.toLong())
            if (!alarm.days.contains(date.dayOfWeek)) continue
            val candidate = ZonedDateTime.of(date, time, now.zone)
            if (candidate.isAfter(now)) return candidate
        }
        return null
    }

    private fun nextOccurrenceTodayOrTomorrow(time: LocalTime, now: ZonedDateTime): ZonedDateTime {
        val today = ZonedDateTime.of(now.toLocalDate(), time, now.zone)
        return if (today.isAfter(now)) {
            today
        } else {
            ZonedDateTime.of(now.toLocalDate().plusDays(1), time, now.zone)
        }
    }
}
