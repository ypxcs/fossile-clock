package io.github.fossile.clock.ui.stopwatch

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class StopwatchFormattingTest {

    @Test
    fun `formats minutes seconds and hundredths without rounding`() {
        assertEquals("00:00.00", format(0L))
        assertEquals("01:02.03", format(62_039L))
        assertEquals("59:59.99", format(3_599_999L))
    }

    @Test
    fun `shows hours without wrapping at a day`() {
        assertEquals("1:00:00.00", format(3_600_000L))
        assertEquals("25:01:02.03", format(90_062_030L))
    }

    private fun format(millis: Long): String = formatStopwatchDuration(millis, Locale.US)
}
