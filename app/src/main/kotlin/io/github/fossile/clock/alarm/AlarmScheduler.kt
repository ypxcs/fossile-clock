package io.github.fossile.clock.alarm

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import io.github.fossile.clock.MainActivity
import io.github.fossile.clock.model.Alarm
import java.time.ZonedDateTime

/**
 * Thin wrapper over [AlarmManager] that schedules alarms as "alarm clock" alarms,
 * which are exact, survive Doze, show the system alarm indicator and are allowed to
 * start a foreground service from the background.
 *
 * Each alarm owns two independent [PendingIntent]s: the fire intent and a separate
 * snooze intent (offset request code) so a snooze never overwrites the next
 * scheduled occurrence, and vice versa.
 */
class AlarmScheduler(private val context: Context) {

    private val alarmManager: AlarmManager = context.getSystemService(AlarmManager::class.java)

    /**
     * (Re)schedules [alarm] for its next occurrence, or removes the pending
     * occurrence when the alarm is disabled.
     *
     * A pending snooze is deliberately left alone: re-arming the recurring schedule
     * after an edit must not swallow the "wake me again" the user just asked for.
     */
    fun schedule(alarm: Alarm) {
        alarmManager.cancel(firePendingIntent(alarm.id, snooze = false))
        if (!alarm.enabled) return
        if (!canScheduleExactAlarms()) return

        val triggerAt = NextAlarmCalculator.nextTrigger(alarm, ZonedDateTime.now()) ?: return
        setAlarmClock(alarm.id, triggerAt.toInstant().toEpochMilli(), snooze = false)
    }

    /** Schedules a one-off repeat of [alarmId] after [minutes]. */
    fun scheduleSnooze(alarmId: Long, minutes: Int) {
        if (!canScheduleExactAlarms()) return
        val triggerAt = ZonedDateTime.now().plusMinutes(minutes.toLong())
        setAlarmClock(alarmId, triggerAt.toInstant().toEpochMilli(), snooze = true)
    }

    /**
     * Fully stops [alarmId]: the pending occurrence and any pending snooze. Used when
     * the alarm is switched off or deleted, where the user's intent is that it should
     * not ring again.
     */
    fun cancel(alarmId: Long) {
        alarmManager.cancel(firePendingIntent(alarmId, snooze = false))
        cancelSnooze(alarmId)
    }

    fun cancelSnooze(alarmId: Long) {
        alarmManager.cancel(firePendingIntent(alarmId, snooze = true))
    }

    /**
     * Lint's MissingPermission check only recognises SCHEDULE_EXACT_ALARM here. This
     * app declares USE_EXACT_ALARM instead, which is the correct choice for an alarm
     * clock: it is a normal permission granted at install, and it satisfies
     * `setAlarmClock` exactly like SCHEDULE_EXACT_ALARM does. Availability is still
     * verified at runtime by [canScheduleExactAlarms].
     */
    @SuppressLint("MissingPermission")
    private fun setAlarmClock(alarmId: Long, triggerAtMillis: Long, snooze: Boolean) {
        val showIntent = PendingIntent.getActivity(
            context,
            requestCode(alarmId, snooze),
            Intent(context, MainActivity::class.java),
            PENDING_INTENT_FLAGS,
        )
        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
            firePendingIntent(alarmId, snooze),
        )
    }

    private fun firePendingIntent(alarmId: Long, snooze: Boolean): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_FIRE
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmReceiver.EXTRA_IS_SNOOZE, snooze)
        }
        return PendingIntent.getBroadcast(context, requestCode(alarmId, snooze), intent, PENDING_INTENT_FLAGS)
    }

    private fun requestCode(alarmId: Long, snooze: Boolean): Int =
        alarmId.toInt() + if (snooze) SNOOZE_REQUEST_OFFSET else 0

    private fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    private companion object {
        const val SNOOZE_REQUEST_OFFSET = 100_000
        const val PENDING_INTENT_FLAGS =
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    }
}
