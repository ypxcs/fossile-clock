package io.github.fossile.clock.timer

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import io.github.fossile.clock.MainActivity

/**
 * Arms the countdown as an "alarm clock" alarm, so it fires exactly even in Doze and
 * is allowed to start a foreground service from the background.
 *
 * `setAlarmClock` rather than `setExactAndAllowWhileIdle`: the latter is throttled in
 * Doze to roughly one dispatch every nine minutes per app, which would delay short
 * timers badly. The trade-off is that a running timer shows up as the device's next
 * alarm, which is at least honest about what is about to happen.
 */
class TimerScheduler(private val context: Context) {

    private val alarmManager: AlarmManager = context.getSystemService(AlarmManager::class.java)

    /**
     * Lint's MissingPermission check only recognises SCHEDULE_EXACT_ALARM; this app
     * declares USE_EXACT_ALARM instead, which is the correct choice for a clock and
     * grants `setAlarmClock` exactly like SCHEDULE_EXACT_ALARM does. Runtime
     * availability is still checked by [canScheduleExactAlarms].
     */
    @SuppressLint("MissingPermission")
    fun schedule(endAtMillis: Long) {
        if (!canScheduleExactAlarms()) return
        val showIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE,
            Intent(context, MainActivity::class.java),
            PENDING_INTENT_FLAGS,
        )
        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(endAtMillis, showIntent),
            firePendingIntent(),
        )
    }

    fun cancel() {
        alarmManager.cancel(firePendingIntent())
    }

    private fun firePendingIntent(): PendingIntent {
        val intent = Intent(context, TimerReceiver::class.java).setAction(TimerReceiver.ACTION_FIRE)
        return PendingIntent.getBroadcast(context, REQUEST_CODE, intent, PENDING_INTENT_FLAGS)
    }

    private fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    private companion object {
        const val REQUEST_CODE = 200_000
        const val PENDING_INTENT_FLAGS =
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    }
}
