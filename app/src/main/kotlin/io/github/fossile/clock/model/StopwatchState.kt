package io.github.fossile.clock.model

internal data class StopwatchSession(
    val accumulatedMillis: Long,
    val startedAtMillis: Long?,
    val splitsMillis: List<Long> = emptyList(),
) {
    val isRunning: Boolean get() = startedAtMillis != null

    fun elapsedAt(nowMillis: Long): Long =
        accumulatedMillis + (startedAtMillis?.let { (nowMillis - it).coerceAtLeast(0L) } ?: 0L)

    fun lapDuration(index: Int): Long = splitsMillis[index] - (splitsMillis.getOrNull(index - 1) ?: 0L)
}

internal enum class StopwatchAction { Start, Pause, Resume, Lap, Reset }

// A null session is idle. Ignore actions that no longer apply to the stored state.
internal fun StopwatchSession?.transition(action: StopwatchAction, nowMillis: Long): StopwatchSession? =
    when (action) {
        StopwatchAction.Start -> this ?: StopwatchSession(0L, nowMillis)
        StopwatchAction.Pause -> if (this?.isRunning == true) {
            copy(accumulatedMillis = elapsedAt(nowMillis), startedAtMillis = null)
        } else this
        StopwatchAction.Resume -> if (this?.isRunning == false) copy(startedAtMillis = nowMillis) else this
        StopwatchAction.Lap -> if (this?.isRunning == true) {
            copy(splitsMillis = splitsMillis + elapsedAt(nowMillis))
        } else this
        StopwatchAction.Reset -> if (this?.isRunning == false) null else this
    }
