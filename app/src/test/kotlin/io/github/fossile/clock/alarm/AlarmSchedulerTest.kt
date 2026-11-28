package io.github.fossile.clock.alarm

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.fossile.clock.model.Alarm
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
class AlarmSchedulerTest {

    private lateinit var context: Context
    private lateinit var alarmManager: AlarmManager
    private lateinit var scheduler: AlarmScheduler

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        alarmManager = context.getSystemService(AlarmManager::class.java)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        scheduler = AlarmScheduler(context)
    }

    @After
    fun tearDown() {
        // Static shadow state: leaving it false would leak into other tests.
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    @Test
    fun `disabled alarm schedules nothing`() {
        scheduler.schedule(Alarm(id = 1, hour = 7, minute = 0, enabled = false))

        assertTrue(shadowOf(alarmManager).scheduledAlarms.isEmpty())
    }

    @Test
    fun `enabled alarm is scheduled as an exact alarm clock for its next occurrence`() {
        scheduler.schedule(Alarm(id = 1, hour = 7, minute = 0))

        val scheduled = shadowOf(alarmManager).scheduledAlarms.single()
        val info = requireNotNull(scheduled.alarmClockInfo)
        assertTrue("showIntent must let the user open the app", info.showIntent != null)

        val trigger = Instant.ofEpochMilli(info.triggerTime).atZone(ZoneId.systemDefault())
        assertEquals(7, trigger.hour)
        assertEquals(0, trigger.minute)
        assertTrue(trigger.isAfter(ZonedDateTime.now().minusSeconds(1)))
        assertTrue(trigger.isBefore(ZonedDateTime.now().plusDays(2)))
    }

    @Test
    fun `re-scheduling an alarm replaces the previous occurrence`() {
        scheduler.schedule(Alarm(id = 1, hour = 7, minute = 0))
        scheduler.schedule(Alarm(id = 1, hour = 8, minute = 15))

        val scheduled = shadowOf(alarmManager).scheduledAlarms.single()
        val trigger = Instant.ofEpochMilli(requireNotNull(scheduled.alarmClockInfo).triggerTime)
            .atZone(ZoneId.systemDefault())
        assertEquals(8, trigger.hour)
        assertEquals(15, trigger.minute)
    }

    @Test
    fun `snooze adds a second alarm a few minutes out`() {
        scheduler.schedule(Alarm(id = 1, hour = 7, minute = 0))

        scheduler.scheduleSnooze(alarmId = 1, minutes = 5)

        val triggers = shadowOf(alarmManager).scheduledAlarms
            .map { requireNotNull(it.alarmClockInfo).triggerTime }
        assertEquals(2, triggers.size)
        val expected = System.currentTimeMillis() + 5 * 60_000L
        assertTrue(
            "one of the alarms should be roughly five minutes away",
            triggers.any { abs(it - expected) < 5_000 },
        )
    }

    @Test
    fun `re-scheduling keeps a pending snooze`() {
        scheduler.schedule(Alarm(id = 1, hour = 7, minute = 0))
        scheduler.scheduleSnooze(alarmId = 1, minutes = 5)

        // Editing or re-enabling the alarm must not swallow the user's snooze.
        scheduler.schedule(Alarm(id = 1, hour = 7, minute = 30))

        val triggers = shadowOf(alarmManager).scheduledAlarms
            .map { requireNotNull(it.alarmClockInfo).triggerTime }
        assertEquals(2, triggers.size)
        val expected = System.currentTimeMillis() + 5 * 60_000L
        assertTrue(
            "the snooze should still be pending",
            triggers.any { abs(it - expected) < 5_000 },
        )
    }

    @Test
    fun `cancel removes the pending occurrence and any snooze`() {
        scheduler.schedule(Alarm(id = 1, hour = 7, minute = 0))
        scheduler.scheduleSnooze(alarmId = 1, minutes = 5)

        scheduler.cancel(1)

        assertTrue(shadowOf(alarmManager).scheduledAlarms.isEmpty())
    }

    @Test
    fun `nothing is scheduled when the app may not use exact alarms`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)

        scheduler.schedule(Alarm(id = 1, hour = 7, minute = 0))

        assertTrue(shadowOf(alarmManager).scheduledAlarms.isEmpty())
    }
}
