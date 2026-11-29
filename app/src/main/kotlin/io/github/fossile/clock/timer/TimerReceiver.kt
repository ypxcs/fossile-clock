package io.github.fossile.clock.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.fossile.clock.ClockApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles everything that mutates the running timer: the exact alarm that reports the
 * countdown finished, and the Pause/Resume/Cancel buttons on the notification.
 *
 * All of it lives in [TimerController] so the broadcast is only a thin, exported-false
 * entry point; the work runs on a coroutine because [goAsync] keeps the receiver alive
 * until [android.content.BroadcastReceiver.PendingResult.finish] is called.
 */
class TimerReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                val controller = (appContext as ClockApplication).container.timerController
                when (intent.action) {
                    ACTION_FIRE -> controller.fire()
                    ACTION_PAUSE -> controller.pause()
                    ACTION_RESUME -> controller.resume()
                    ACTION_CANCEL -> controller.cancel()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_FIRE = "io.github.fossile.clock.action.TIMER_FIRE"
        const val ACTION_PAUSE = "io.github.fossile.clock.action.TIMER_PAUSE"
        const val ACTION_RESUME = "io.github.fossile.clock.action.TIMER_RESUME"
        const val ACTION_CANCEL = "io.github.fossile.clock.action.TIMER_CANCEL"
    }
}
