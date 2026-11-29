package io.github.fossile.clock.model

/**
 * The single countdown timer the app can run at a time, kept free of Android types.
 *
 * Both boundaries are wall-clock milliseconds. Deriving everything from
 * [Running.endAtMillis] rather than an in-memory counter is what lets a running timer
 * survive process death and a reboot: the stored end instant stays meaningful after
 * the process is gone.
 */
sealed interface TimerState {

    /** No timer is set. */
    data object Idle : TimerState

    /** Counting down towards [endAtMillis], which was [durationMillis] after it started. */
    data class Running(
        val endAtMillis: Long,
        val durationMillis: Long,
    ) : TimerState

    /** Stopped with [remainingMillis] left of the original [durationMillis]. */
    data class Paused(
        val remainingMillis: Long,
        val durationMillis: Long,
    ) : TimerState

    companion object {
        fun start(nowMillis: Long, durationMillis: Long): Running =
            Running(endAtMillis = nowMillis + durationMillis, durationMillis = durationMillis)

        fun pause(nowMillis: Long, running: Running): Paused =
            Paused(remainingMillis = running.remainingAt(nowMillis), durationMillis = running.durationMillis)

        fun resume(nowMillis: Long, paused: Paused): Running =
            Running(endAtMillis = nowMillis + paused.remainingMillis, durationMillis = paused.durationMillis)
    }
}

/** Milliseconds left at [nowMillis]; always `0` for [TimerState.Idle]. */
fun TimerState.remainingAt(nowMillis: Long): Long = when (this) {
    TimerState.Idle -> 0L
    is TimerState.Running -> (endAtMillis - nowMillis).coerceAtLeast(0L)
    is TimerState.Paused -> remainingMillis
}

/** The configured countdown length, or `null` when idle. */
fun TimerState.totalDurationMillis(): Long? = when (this) {
    TimerState.Idle -> null
    is TimerState.Running -> durationMillis
    is TimerState.Paused -> durationMillis
}

/** Elapsed fraction in `0f..1f`, used for the on-screen progress bar. */
fun TimerState.progressAt(nowMillis: Long): Float {
    val total = totalDurationMillis() ?: return 0f
    if (total <= 0L) return 0f
    val elapsed = total - remainingAt(nowMillis)
    return (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
}
