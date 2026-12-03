package io.github.fossile.clock.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StopwatchStateTest {

    @Test
    fun `elapsed time ignores time spent paused`() {
        val running = startAt(100L)
        assertEquals(2_000L, running.elapsedAt(2_100L))

        val paused = requireNotNull(running.transition(StopwatchAction.Pause, 3_000L))
        assertEquals(2_900L, paused.elapsedAt(10_000L))

        val resumed = requireNotNull(paused.transition(StopwatchAction.Resume, 10_000L))
        assertEquals(4_000L, resumed.elapsedAt(11_100L))
    }

    @Test
    fun `laps record cumulative splits and measure from the previous lap`() {
        val first = startAt(100L).transition(StopwatchAction.Lap, 1_100L)
        val paused = first.transition(StopwatchAction.Pause, 1_500L)
        val resumed = paused.transition(StopwatchAction.Resume, 5_000L)
        val second = requireNotNull(resumed.transition(StopwatchAction.Lap, 5_900L))

        assertEquals(listOf(1_000L, 2_300L), second.splitsMillis)
        assertEquals(1_000L, second.lapDuration(0))
        assertEquals(1_300L, second.lapDuration(1))
    }

    @Test
    fun `out of state actions do not alter the session`() {
        val running = startAt(100L)
        val paused = running.transition(StopwatchAction.Pause, 200L)

        assertNull(null.transition(StopwatchAction.Lap, 100L))
        assertEquals(running, running.transition(StopwatchAction.Start, 300L))
        assertEquals(running, running.transition(StopwatchAction.Resume, 300L))
        assertEquals(running, running.transition(StopwatchAction.Reset, 300L))
        assertEquals(paused, paused.transition(StopwatchAction.Pause, 300L))
        assertEquals(paused, paused.transition(StopwatchAction.Lap, 300L))
    }

    @Test
    fun `reset clears elapsed time and laps`() {
        val paused = startAt(100L)
            .transition(StopwatchAction.Lap, 200L)
            .transition(StopwatchAction.Pause, 300L)
        val reset = paused.transition(StopwatchAction.Reset, 400L)
        val fresh = requireNotNull(reset.transition(StopwatchAction.Start, 500L))

        assertNull(reset)
        assertEquals(0L, fresh.elapsedAt(500L))
        assertEquals(emptyList<Long>(), fresh.splitsMillis)
    }

    private fun startAt(nowMillis: Long): StopwatchSession =
        requireNotNull(null.transition(StopwatchAction.Start, nowMillis))
}
