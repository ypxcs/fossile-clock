package io.github.fossile.clock.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.fossile.clock.ClockApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Re-arms every enabled alarm after a reboot, a clock/timezone change or an app
 * update, since the system drops pending alarms in those cases. A running timer is
 * re-armed the same way.
 *
 * It only schedules — never starts the ringing service, which Android 15 forbids
 * from a `BOOT_COMPLETED` receiver.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED_ACTIONS) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                val container = (appContext as ClockApplication).container
                container.alarmRepository.getEnabledAlarms().forEach { alarm ->
                    container.alarmScheduler.schedule(alarm)
                }
                container.timerController.onBoot()
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
        )
    }
}
