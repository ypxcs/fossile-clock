package io.github.fossile.clock.alarm

import io.github.fossile.clock.model.Alarm
import io.github.fossile.clock.model.DaysOfWeek
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmFireDecisionsTest {

    @Test
    fun `a disabled alarm that was not snoozed is ignored`() {
        val alarm = Alarm(id = 1, hour = 7, minute = 0, enabled = false)

        assertEquals(
            AlarmFireDecisions.Outcome.Ignore,
            AlarmFireDecisions.decide(alarm, isSnooze = false),
        )
    }

    @Test
    fun `a one-shot alarm rings and switches itself off`() {
        val alarm = Alarm(id = 1, hour = 7, minute = 0, enabled = true)

        assertEquals(
            AlarmFireDecisions.Outcome.RingAndDisable,
            AlarmFireDecisions.decide(alarm, isSnooze = false),
        )
    }

    @Test
    fun `a repeating alarm rings and is re-armed`() {
        val alarm = Alarm(
            id = 1,
            hour = 7,
            minute = 0,
            days = DaysOfWeek.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY),
            enabled = true,
        )

        assertEquals(
            AlarmFireDecisions.Outcome.RingAndReschedule,
            AlarmFireDecisions.decide(alarm, isSnooze = false),
        )
    }

    @Test
    fun `a snooze rings even when the alarm is now disabled`() {
        // The one-shot that set the snooze switched itself off when it fired.
        val alarm = Alarm(id = 1, hour = 7, minute = 0, enabled = false)

        assertEquals(
            AlarmFireDecisions.Outcome.RingFromSnooze,
            AlarmFireDecisions.decide(alarm, isSnooze = true),
        )
    }
}
