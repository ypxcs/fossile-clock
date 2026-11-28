package io.github.fossile.clock.model

import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DaysOfWeekTest {

    @Test
    fun `none has no selected days`() {
        val days = DaysOfWeek(DaysOfWeek.NONE)

        assertFalse(days.isRepeating)
        assertEquals(0, days.count)
        assertTrue(days.days.isEmpty())
    }

    @Test
    fun `every day sets all seven bits`() {
        assertEquals(DaysOfWeek.MASK_ALL, DaysOfWeek.EVERY_DAY.mask)
        assertEquals(7, DaysOfWeek.EVERY_DAY.count)
        assertTrue(DaysOfWeek.EVERY_DAY.isRepeating)
    }

    @Test
    fun `bits are monday first`() {
        assertEquals(1 shl 0, DaysOfWeek.bit(DayOfWeek.MONDAY))
        assertEquals(1 shl 6, DaysOfWeek.bit(DayOfWeek.SUNDAY))
    }

    @Test
    fun `toggle adds then removes a day`() {
        val added = DaysOfWeek(DaysOfWeek.NONE).toggle(DayOfWeek.THURSDAY)
        assertTrue(added.contains(DayOfWeek.THURSDAY))

        val removed = added.toggle(DayOfWeek.THURSDAY)
        assertFalse(removed.contains(DayOfWeek.THURSDAY))
        assertEquals(DaysOfWeek.NONE, removed.mask)
    }

    @Test
    fun `weekday and weekend presets are disjoint and cover the week`() {
        assertEquals(5, DaysOfWeek.WEEKDAYS.count)
        assertEquals(2, DaysOfWeek.WEEKEND.count)
        assertEquals(DaysOfWeek.MASK_ALL, DaysOfWeek.WEEKDAYS.mask or DaysOfWeek.WEEKEND.mask)
        assertEquals(DaysOfWeek.NONE, DaysOfWeek.WEEKDAYS.mask and DaysOfWeek.WEEKEND.mask)
    }

    @Test
    fun `days are exposed monday first`() {
        val days = DaysOfWeek.of(DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.FRIDAY)
        assertEquals(listOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY, DayOfWeek.SUNDAY), days.days.toList())
    }

    @Test
    fun `fromMask discards out of range bits`() {
        assertEquals(DaysOfWeek.NONE, DaysOfWeek.fromMask(1 shl 7).mask)
        assertEquals(DaysOfWeek.MASK_ALL, DaysOfWeek.fromMask(-1).mask)
    }
}
