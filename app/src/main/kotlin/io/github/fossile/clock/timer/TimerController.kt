package io.github.fossile.clock.timer

import android.content.Context
import io.github.fossile.clock.data.prefs.TimerRepository
import io.github.fossile.clock.model.TimerState
import io.github.fossile.clock.model.remainingAt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/**
 * The single owner of the countdown's side effects: persistence, the exact alarm that
 * ends it and its notification.
 *
 * Both the UI and [TimerReceiver] go through here, so a pause started from the screen
 * and one started from the notification cannot diverge. The clock is injectable so the
 * state transitions can be tested without waiting for real time to pass.
 */
class TimerController(
    context: Context,
    private val repository: TimerRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) {

    private val appContext = context.applicationContext
    private val scheduler = TimerScheduler(appContext)

    /** The persisted timer, for the UI to observe. */
    val state: Flow<TimerState> = repository.state

    /** Starts a countdown of [durationMillis] from now. No-op for a zero duration. */
    suspend fun start(durationMillis: Long) {
        if (durationMillis <= 0L) return
        val running = TimerState.start(clock(), durationMillis)
        repository.save(running)
        scheduler.schedule(running.endAtMillis)
        TimerNotifications.showRunning(appContext, running)
    }

    suspend fun pause() {
        val running = repository.state.first() as? TimerState.Running ?: return
        val paused = TimerState.pause(clock(), running)
        repository.save(paused)
        scheduler.cancel()
        TimerNotifications.showPaused(appContext, paused)
    }

    suspend fun resume() {
        val paused = repository.state.first() as? TimerState.Paused ?: return
        val running = TimerState.resume(clock(), paused)
        repository.save(running)
        scheduler.schedule(running.endAtMillis)
        TimerNotifications.showRunning(appContext, running)
    }

    /** Fully stops the timer, whether it is running or paused. */
    suspend fun cancel() {
        repository.save(TimerState.Idle)
        scheduler.cancel()
        TimerNotifications.cancelProgress(appContext)
    }

    /** Called when the exact alarm reports the countdown ended: clear it and ring. */
    suspend fun fire() {
        // A stale alarm (the timer was replaced or cancelled) must not ring.
        if (repository.state.first() !is TimerState.Running) return
        repository.save(TimerState.Idle)
        TimerNotifications.cancelProgress(appContext)
        TimerRingingService.start(appContext)
    }

    /**
     * Re-arms the timer after a reboot or a clock change.
     *
     * A countdown whose end passed while the device was off is dropped rather than
     * rung: the user asked for a timer, not for an alarm to go off at 4 a.m. because
     * the phone happened to be shut down.
     */
    suspend fun onBoot() {
        val state = repository.state.first()
        val running = state as? TimerState.Running
        when {
            running != null && running.remainingAt(clock()) > 0L -> {
                scheduler.schedule(running.endAtMillis)
                TimerNotifications.showRunning(appContext, running)
            }

            running != null -> {
                repository.save(TimerState.Idle)
                TimerNotifications.cancelProgress(appContext)
            }

            state is TimerState.Paused -> TimerNotifications.showPaused(appContext, state)

            else -> Unit
        }
    }
}
