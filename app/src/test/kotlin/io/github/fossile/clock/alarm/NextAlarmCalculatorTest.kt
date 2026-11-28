package io.github.fossile.clock.alarm

import io.github.fossile.clock.model.Alarm
import io.github.fossile.clock.model.DaysOfWeek
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NextAlarmCalculatorTest {

    // A zone with daylight-saving transitions, so the tricky days are covered.
    private val zone: ZoneId = ZoneId.of("Europe/Berlin")

    private fun at(date: String, time: String): ZonedDateTime =
        ZonedDateTime.of(LocalDate.parse(date), LocalTime.parse(time), zone)

    @Test
    fun `disabled alarm has no trigger`() {
        val alarm = Alarm(hour = 7, minute = 0, enabled = false)

        assertNull(NextAlarmCalculator.nextTrigger(alarm, at("2026-05-04", "06:00")))
    }

    @Test
    fun `one shot alarm later today fires today`() {
        val alarm = Alarm(hour = 7, minute = 30)

        assertEquals(
            at("2026-05-04", "07:30"),
            NextAlarmCalculator.nextTrigger(alarm, at("2026-05-04", "06:00")),
        )
    }

    @Test
    fun `one shot alarm already passed fires tomorrow`() {
        val alarm = Alarm(hour = 7, minute = 30)

        assertEquals(
            at("2026-05-05", "07:30"),
            NextAlarmCalculator.nextTrigger(alarm, at("2026-05-04", "08:00")),
        )
    }

    @Test
    fun `one shot alarm exactly now rolls to tomorrow`() {
        val alarm = Alarm(hour = 6, minute = 0)

        assertEquals(
            at("2026-05-05", "06:00"),
            NextAlarmCalculator.nextTrigger(alarm, at("2026-05-04", "06:00")),
        )
    }

    @Test
    fun `repeating alarm later today fires today`() {
        // 2026-05-04 is a Monday.
        val alarm = Alarm(hour = 9, minute = 0, days = DaysOfWeek.of(DayOfWeek.MONDAY))

        assertEquals(
            at("2026-05-04", "09:00"),
            NextAlarmCalculator.nextTrigger(alarm, at("2026-05-04", "07:00")),
        )
    }

    @Test
    fun `repeating alarm uses the next selected day`() {
        val alarm = Alarm(
            hour = 9,
            minute = 0,
            days = DaysOfWeek.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
        )

        val next = NextAlarmCalculator.nextTrigger(alarm, at("2026-05-04", "10:00"))

        assertEquals(at("2026-05-06", "09:00"), next)
        assertEquals(DayOfWeek.WEDNESDAY, next!!.dayOfWeek)
    }

    @Test
    fun `repeating alarm wraps to the same weekday next week`() {
        val alarm = Alarm(hour = 9, minute = 0, days = DaysOfWeek.of(DayOfWeek.MONDAY))

        assertEquals(
            at("2026-05-11", "09:00"),
            NextAlarmCalculator.nextTrigger(alarm, at("2026-05-04", "10:00")),
        )
    }

    @Test
    fun `alarm in the skipped hour moves past the spring-forward gap`() {
        // Europe/Berlin skips 02:00-03:00 on 2026-03-29.
        val alarm = Alarm(hour = 2, minute = 30)

        val next = NextAlarmCalculator.nextTrigger(alarm, at("2026-03-28", "12:00"))!!

        assertEquals(LocalDate.parse("2026-03-29"), next.toLocalDate())
        // 02:30 does not exist that day, so java.time resolves it past the gap.
        assertEquals(3, next.hour)
        assertEquals(30, next.minute)
    }

    @Test
    fun `ambiguous alarm time during fall back uses the earlier offset`() {
        // Europe/Berlin repeats 02:00-03:00 on 2026-10-25, so 02:30 happens twice.
        // The alarm must fire at the first occurrence (the "summer" offset).
        val alarm = Alarm(hour = 2, minute = 30)

        val next = NextAlarmCalculator.nextTrigger(alarm, at("2026-10-24", "12:00"))!!

        assertEquals(LocalDate.parse("2026-10-25"), next.toLocalDate())
        assertEquals(2, next.hour)
        assertEquals(ZoneOffset.ofHours(2), next.offset)
    }

    @Test
    fun `repeating and one-shot alarms resolve an ambiguous time the same way`() {
        val sunday = DaysOfWeek.of(DayOfWeek.SUNDAY)
        // 2026-10-25 is a Sunday.
        val repeating = NextAlarmCalculator.nextTrigger(
            Alarm(hour = 2, minute = 30, days = sunday),
            at("2026-10-24", "12:00"),
        )
        val oneShot = NextAlarmCalculator.nextTrigger(
            Alarm(hour = 2, minute = 30),
            at("2026-10-24", "12:00"),
        )

        assertEquals(oneShot, repeating)
    }
}
