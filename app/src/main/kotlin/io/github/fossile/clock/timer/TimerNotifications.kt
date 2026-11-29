package io.github.fossile.clock.timer

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.fossile.clock.MainActivity
import io.github.fossile.clock.R
import io.github.fossile.clock.model.TimerState

/**
 * Channels, the ongoing countdown notification and the finished alert.
 *
 * The countdown is rendered by the system with a native chronometer: posting it once
 * with the end instant means it keeps ticking even if the app process is killed, so
 * no foreground service has to be kept alive for the duration of the timer.
 */
object TimerNotifications {

    const val CHANNEL_PROGRESS = "timer_progress"
    const val CHANNEL_FINISHED = "timer_finished"
    const val PROGRESS_NOTIFICATION_ID = 2001
    const val FINISHED_NOTIFICATION_ID = 2002

    fun createChannels(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(
            NotificationChannelCompat
                .Builder(CHANNEL_PROGRESS, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(context.getString(R.string.timer_channel_progress_name))
                .setDescription(context.getString(R.string.timer_channel_progress_description))
                .build(),
        )
        manager.createNotificationChannel(
            NotificationChannelCompat
                .Builder(CHANNEL_FINISHED, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName(context.getString(R.string.timer_channel_finished_name))
                .setDescription(context.getString(R.string.timer_channel_finished_description))
                // The sound is played by the service so it can loop and honour the
                // alarm volume stream; the channel itself stays silent.
                .setSound(null, null)
                .setVibrationEnabled(false)
                .build(),
        )
    }

    /** Ongoing notification with a live countdown towards [running]'s end instant. */
    fun showRunning(context: Context, running: TimerState.Running) {
        if (!canPostNotifications(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setContentTitle(context.getString(R.string.timer_notification_title))
            .setWhen(running.endAtMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppIntent(context))
            .addAction(0, context.getString(R.string.timer_action_pause), timerAction(context, TimerReceiver.ACTION_PAUSE))
            .addAction(0, context.getString(R.string.timer_action_cancel), timerAction(context, TimerReceiver.ACTION_CANCEL))
            .build()
        post(context, notification)
    }

    /** Ongoing notification for a stopped timer, showing the time left. */
    fun showPaused(context: Context, paused: TimerState.Paused) {
        if (!canPostNotifications(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setContentTitle(context.getString(R.string.timer_notification_paused_title))
            .setContentText(formatTimerDuration(paused.remainingMillis))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppIntent(context))
            .addAction(0, context.getString(R.string.timer_action_resume), timerAction(context, TimerReceiver.ACTION_RESUME))
            .addAction(0, context.getString(R.string.timer_action_cancel), timerAction(context, TimerReceiver.ACTION_CANCEL))
            .build()
        post(context, notification)
    }

    fun cancelProgress(context: Context) {
        NotificationManagerCompat.from(context).cancel(PROGRESS_NOTIFICATION_ID)
    }

    /** The high-priority alert posted by [TimerRingingService] when a timer ends. */
    fun buildFinishedNotification(context: Context) =
        NotificationCompat.Builder(context, CHANNEL_FINISHED)
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setContentTitle(context.getString(R.string.timer_finished_title))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(openAppIntent(context))
            .addAction(0, context.getString(R.string.timer_action_stop), stopServiceIntent(context))
            .build()

    private fun timerAction(context: Context, action: String): PendingIntent {
        val intent = Intent(context, TimerReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context,
            action.hashCode(),
            intent,
            PENDING_INTENT_FLAGS,
        )
    }

    private fun stopServiceIntent(context: Context): PendingIntent {
        val intent = Intent(context, TimerRingingService::class.java)
            .setAction(TimerRingingService.ACTION_STOP)
        return PendingIntent.getService(context, STOP_REQUEST_CODE, intent, PENDING_INTENT_FLAGS)
    }

    private fun openAppIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        OPEN_APP_REQUEST_CODE,
        Intent(context, MainActivity::class.java),
        PENDING_INTENT_FLAGS,
    )

    /**
     * The countdown notification is a convenience, not the timer itself: if the user
     * denied POST_NOTIFICATIONS the timer still fires and rings, so a missing
     * permission just skips posting instead of failing.
     */
    private fun canPostNotifications(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Lint's flow analysis does not follow the guard across [canPostNotifications], so
     * the permission is asserted here instead: the only caller of this method checks
     * it first, and a denied permission at worst loses the notification.
     */
    @SuppressLint("MissingPermission")
    private fun post(context: Context, notification: Notification) {
        NotificationManagerCompat.from(context).notify(PROGRESS_NOTIFICATION_ID, notification)
    }

    private const val OPEN_APP_REQUEST_CODE = 2100
    private const val STOP_REQUEST_CODE = 2101
    private const val PENDING_INTENT_FLAGS =
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
}
