package io.github.fossile.clock.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimerStateTest {

    @Test
    fun `start anchors the end instant one duration ahead`() {
        val running = TimerState.start(nowMillis = 1_000L, durationMillis = 60_000L)

        assertEquals(61_000L, running.endAtMillis)
        assertEquals((61_000L - 20_000L), running.remainingAt(20_000L))
    }

    @Test
    fun `remaining counts down and never goes negative`() {
        val running = TimerState.Running(endAtMillis = 5_000L, durationMillis = 5_000L)

        assertEquals(5_000L, running.remainingAt(0L))
        assertEquals(1L, running.remainingAt(4_999L))
        assertEquals(0L, running.remainingAt(6_000L))
    }

    @Test
    fun `pause keeps what is left and resume re-anchors it`() {
        val running = TimerState.start(nowMillis = 0L, durationMillis = 60_000L)

        val paused = TimerState.pause(nowMillis = 20_000L, running = running)
        assertEquals(TimerState.Paused(remainingMillis = 40_000L, durationMillis = 60_000L), paused)
        assertEquals("a paused timer stops counting down", 40_000L, paused.remainingAt(90_000L))

        val resumed = TimerState.resume(nowMillis = 100_000L, paused = paused)
        assertEquals(140_000L, resumed.endAtMillis)
        assertEquals(60_000L, resumed.durationMillis)
    }

    @Test
    fun `progress grows from zero to one and is preserved across a pause`() {
        val running = TimerState.start(nowMillis = 0L, durationMillis = 100_000L)

        assertEquals(0f, running.progressAt(0L), 0.001f)
        assertEquals(0.25f, running.progressAt(25_000L), 0.001f)
        assertEquals(1f, running.progressAt(250_000L), 0.001f)

        val halfway = TimerState.pause(nowMillis = 50_000L, running = running)
        assertEquals(0.5f, halfway.progressAt(999_999L), 0.001f)
    }

    @Test
    fun `idle has no duration, no remaining time and no progress`() {
        assertNull(TimerState.Idle.totalDurationMillis())
        assertEquals(0L, TimerState.Idle.remainingAt(1_000L))
        assertEquals(0f, TimerState.Idle.progressAt(1_000L), 0.001f)
    }
}
