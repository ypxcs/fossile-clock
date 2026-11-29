package io.github.fossile.clock.ui.timer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerInputTest {

    @Test
    fun `sanitizing keeps at most two digits and drops everything else`() {
        assertEquals("12", sanitizeTimerUnit("a1b2c3"))
        assertEquals("5", sanitizeTimerUnit("05"))
        assertEquals("", sanitizeTimerUnit("abc"))
        assertEquals("", sanitizeTimerUnit("000"))
    }

    @Test
    fun `an empty form has no duration and cannot start`() {
        val inputs = TimerInputs()

        assertEquals(0L, inputs.durationMillis)
        assertFalse(inputs.canStart)
    }

    @Test
    fun `the three fields combine into milliseconds`() {
        val inputs = TimerInputs(hours = "1", minutes = "2", seconds = "3")

        assertEquals(((1 * 3600L) + (2 * 60L) + 3L) * 1000L, inputs.durationMillis)
        assertTrue(inputs.canStart)
    }

    @Test
    fun `minutes and seconds clamp to under a minute, hours cap at ninety nine`() {
        val overflow = parseTimerDuration(hours = "0", minutes = "60", seconds = "60")
        assertEquals(((59L * 60L) + 59L) * 1000L, overflow)

        val huge = parseTimerDuration(hours = "999", minutes = "0", seconds = "0")
        assertEquals(99L * 3600L * 1000L, huge)
    }
}
