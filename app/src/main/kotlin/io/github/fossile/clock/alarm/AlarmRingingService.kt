package io.github.fossile.clock.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.fossile.clock.model.Alarm
import io.github.fossile.clock.model.AlarmSound

/**
 * Rings a firing alarm: an ongoing foreground service of type `mediaPlayback` that
 * loops the alarm's own sound (defaulting to the device alarm sound), vibrates and
 * holds a partial wake lock until the user stops or snoozes.
 *
 * The alarm's fields are passed in as intent extras so the service can post its
 * notification immediately, without a database round trip inside the
 * `startForeground` deadline.
 */
class AlarmRingingService : Service() {

    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var alarmId: Long = Alarm.NO_ID
    private var snoozeMinutes: Int = Alarm.DEFAULT_SNOOZE_MINUTES
    private var vibrate: Boolean = true
    private var sound: AlarmSound = AlarmSound.Default

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopRinging()
                return START_NOT_STICKY
            }

            ACTION_SNOOZE -> {
                snooze()
                return START_NOT_STICKY
            }
        }

        alarmId = intent?.getLongExtra(EXTRA_ALARM_ID, Alarm.NO_ID) ?: Alarm.NO_ID
        if (alarmId == Alarm.NO_ID) {
            stopSelf()
            return START_NOT_STICKY
        }

        val hour = intent?.getIntExtra(EXTRA_HOUR, 0) ?: 0
        val minute = intent?.getIntExtra(EXTRA_MINUTE, 0) ?: 0
        val label = intent?.getStringExtra(EXTRA_LABEL).orEmpty()
        snoozeMinutes = intent?.getIntExtra(EXTRA_SNOOZE_MINUTES, Alarm.DEFAULT_SNOOZE_MINUTES)
            ?: Alarm.DEFAULT_SNOOZE_MINUTES
        vibrate = intent?.getBooleanExtra(EXTRA_VIBRATE, true) ?: true
        sound = AlarmSound.fromStored(intent?.getStringExtra(EXTRA_RINGTONE_URI))

        ServiceCompat.startForeground(
            this,
            AlarmNotifications.RINGING_NOTIFICATION_ID,
            AlarmNotifications.buildRingingNotification(this, alarmId, hour, minute, label),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            },
        )

        acquireWakeLock()
        startPlayback()
        startVibration()

        // Not sticky: a restart would arrive without the alarm's extras, so there
        // would be nothing to ring for.
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        releasePlayback()
        super.onDestroy()
    }

    private fun startPlayback() {
        // A second alarm can arrive while one is already ringing; drop the previous
        // player instead of leaking it and playing both at once.
        player?.runCatching { release() }
        player = null

        // A silent alarm deliberately has no candidates; a custom sound falls back
        // to the default, so a deleted file still wakes the user.
        val defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        player = sound.playbackCandidates(defaultUri?.toString())
            .firstNotNullOfOrNull { AlarmSoundPlayer.open(this, it) }
    }

    private fun startVibration() {
        vibrator?.cancel()
        vibrator = null
        if (!vibrate) return
        val manager = getSystemService(Vibrator::class.java) ?: return
        vibrator = manager
        runCatching { manager.vibrate(VibrationEffect.createWaveform(VIBRATION_PATTERN, 0)) }
    }

    private fun acquireWakeLock() {
        wakeLock?.runCatching { if (isHeld) release() }
        wakeLock = null
        val manager = getSystemService(PowerManager::class.java) ?: return
        wakeLock = manager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG).apply {
            setReferenceCounted(false)
            acquire(WAKE_LOCK_TIMEOUT_MILLIS)
        }
    }

    private fun snooze() {
        if (alarmId != Alarm.NO_ID) {
            AlarmScheduler(this).scheduleSnooze(alarmId, snoozeMinutes)
        }
        stopRinging()
    }

    private fun stopRinging() {
        releasePlayback()
        NotificationManagerCompat.from(this).cancel(AlarmNotifications.RINGING_NOTIFICATION_ID)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        // Lets the full-screen ringing activity dismiss itself.
        sendBroadcast(Intent(ACTION_RINGING_STOPPED).setPackage(packageName))
        stopSelf()
    }

    private fun releasePlayback() {
        player?.runCatching {
            if (isPlaying) stop()
            release()
        }
        player = null
        vibrator?.cancel()
        vibrator = null
        wakeLock?.runCatching { if (isHeld) release() }
        wakeLock = null
    }

    companion object {
        const val ACTION_STOP = "io.github.fossile.clock.action.ALARM_STOP"
        const val ACTION_SNOOZE = "io.github.fossile.clock.action.ALARM_SNOOZE"
        const val ACTION_RINGING_STOPPED = "io.github.fossile.clock.action.ALARM_RINGING_STOPPED"

        const val EXTRA_ALARM_ID = "alarm_id"
        const val EXTRA_HOUR = "alarm_hour"
        const val EXTRA_MINUTE = "alarm_minute"
        const val EXTRA_LABEL = "alarm_label"
        const val EXTRA_SNOOZE_MINUTES = "alarm_snooze_minutes"
        const val EXTRA_VIBRATE = "alarm_vibrate"
        const val EXTRA_RINGTONE_URI = "alarm_ringtone_uri"

        private const val WAKE_LOCK_TAG = "FossileClock:ringing"
        private const val WAKE_LOCK_TIMEOUT_MILLIS = 10 * 60 * 1000L
        private val VIBRATION_PATTERN = longArrayOf(0, 800, 800)

        fun start(context: Context, alarm: Alarm) {
            val intent = Intent(context, AlarmRingingService::class.java).apply {
                putExtra(EXTRA_ALARM_ID, alarm.id)
                putExtra(EXTRA_HOUR, alarm.hour)
                putExtra(EXTRA_MINUTE, alarm.minute)
                putExtra(EXTRA_LABEL, alarm.label)
                putExtra(EXTRA_SNOOZE_MINUTES, alarm.snoozeMinutes)
                putExtra(EXTRA_VIBRATE, alarm.vibrate)
                putExtra(EXTRA_RINGTONE_URI, alarm.ringtoneUri)
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
