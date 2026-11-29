package io.github.fossile.clock.timer

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.fossile.clock.alarm.Ringer

/**
 * Rings when a timer finishes: an ongoing `mediaPlayback` foreground service that
 * loops the device's alarm sound and vibrates until the user stops it.
 *
 * The finished timer is presented as a high-priority notification rather than a
 * full-screen activity, so a timer that ends while the phone is in a pocket buzzes
 * and shows up without taking over the screen.
 */
class TimerRingingService : Service() {

    private val ringer = Ringer(this)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopRinging()
            return START_NOT_STICKY
        }

        ServiceCompat.startForeground(
            this,
            TimerNotifications.FINISHED_NOTIFICATION_ID,
            TimerNotifications.buildFinishedNotification(this),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            },
        )

        ringer.start(defaultAlarmSound(), vibrate = true)

        // Not sticky: a restart would have no timer to point at, and the notification
        // would reappear long after the user dismissed it.
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        ringer.stop()
        super.onDestroy()
    }

    private fun defaultAlarmSound(): List<String> {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        return listOfNotNull(uri?.toString())
    }

    private fun stopRinging() {
        ringer.stop()
        NotificationManagerCompat.from(this).cancel(TimerNotifications.FINISHED_NOTIFICATION_ID)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        const val ACTION_STOP = "io.github.fossile.clock.action.TIMER_STOP"

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, TimerRingingService::class.java))
        }
    }
}
