package io.github.fossile.clock.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.fossile.clock.ClockApplication
import io.github.fossile.clock.model.Alarm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles an alarm firing: re-arms repeating alarms (or switches a one-shot alarm
 * off) and then starts the ringing service.
 *
 * Re-arming happens before ringing so a repeat survives the user never touching the
 * device, and the snooze path keeps its own separate pending intent.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE) return

        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, Alarm.NO_ID)
        val isSnooze = intent.getBooleanExtra(EXTRA_IS_SNOOZE, false)
        if (alarmId == Alarm.NO_ID) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                val container = (appContext as ClockApplication).container
                val alarm = container.alarmRepository.getAlarm(alarmId) ?: return@launch

                when (AlarmFireDecisions.decide(alarm, isSnooze)) {
                    AlarmFireDecisions.Outcome.Ignore -> return@launch
                    AlarmFireDecisions.Outcome.RingFromSnooze ->
                        container.alarmScheduler.cancelSnooze(alarmId)
                    AlarmFireDecisions.Outcome.RingAndReschedule ->
                        container.alarmScheduler.schedule(alarm)
                    AlarmFireDecisions.Outcome.RingAndDisable ->
                        container.alarmRepository.setEnabled(alarmId, false)
                }

                AlarmRingingService.start(appContext, alarm)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_FIRE = "io.github.fossile.clock.action.ALARM_FIRE"
        const val EXTRA_ALARM_ID = "alarm_id"
        const val EXTRA_IS_SNOOZE = "is_snooze"
    }
}
