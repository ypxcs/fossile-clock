package io.github.fossile.clock.timer

import org.junit.Assert.assertEquals
import org.junit.Test

class TimerFormattingTest {

    @Test
    fun `under an hour is minutes and seconds`() {
        assertEquals("0:30", formatTimerDuration(30_000L))
        assertEquals("5:00", formatTimerDuration(300_000L))
        assertEquals("59:59", formatTimerDuration(3_599_000L))
    }

    @Test
    fun `an hour or more gains an hours field`() {
        assertEquals("1:00:00", formatTimerDuration(3_600_000L))
        assertEquals("2:03:04", formatTimerDuration(7_384_000L))
    }

    @Test
    fun `partial seconds round up so zero only shows when finished`() {
        assertEquals("0:01", formatTimerDuration(1L))
        assertEquals("0:00", formatTimerDuration(0L))
    }

    @Test
    fun `negative input clamps to zero`() {
        assertEquals("0:00", formatTimerDuration(-5_000L))
    }
}
