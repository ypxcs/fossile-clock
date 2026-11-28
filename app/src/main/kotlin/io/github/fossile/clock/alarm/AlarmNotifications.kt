package io.github.fossile.clock.alarm

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.fossile.clock.R
import java.util.Calendar

/** Builds the alarm notification channel and the ringing notification. */
object AlarmNotifications {

    const val CHANNEL_ALARM = "alarm_ringing"
    const val RINGING_NOTIFICATION_ID = 1001

    fun createChannels(context: Context) {
        val channel = NotificationChannelCompat
            .Builder(CHANNEL_ALARM, NotificationManagerCompat.IMPORTANCE_HIGH)
            .setName(context.getString(R.string.notification_channel_alarm))
            .setDescription(context.getString(R.string.notification_channel_alarm_description))
            // The ringtone is played by the service so it can loop and honour the
            // alarm volume stream; the channel itself stays silent.
            .setSound(null, null)
            .setVibrationEnabled(false)
            .build()
        NotificationManagerCompat.from(context).createNotificationChannel(channel)
    }

    fun buildRingingNotification(
        context: Context,
        alarmId: Long,
        hour: Int,
        minute: Int,
        label: String,
    ) = NotificationCompat.Builder(context, CHANNEL_ALARM)
        .setSmallIcon(R.drawable.ic_notification_alarm)
        .setContentTitle(formatTime(context, hour, minute))
        .setContentText(label.ifBlank { context.getString(R.string.alarm_ringing_default_label) })
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setPriority(NotificationCompat.PRIORITY_MAX)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setOngoing(true)
        .setAutoCancel(false)
        .setContentIntent(ringingActivityIntent(context, alarmId, hour, minute, label))
        .setFullScreenIntent(ringingActivityIntent(context, alarmId, hour, minute, label), true)
        .addAction(0, context.getString(R.string.alarm_action_snooze), serviceAction(context, AlarmRingingService.ACTION_SNOOZE, alarmId))
        .addAction(0, context.getString(R.string.alarm_action_stop), serviceAction(context, AlarmRingingService.ACTION_STOP, alarmId))
        .build()

    private fun ringingActivityIntent(
        context: Context,
        alarmId: Long,
        hour: Int,
        minute: Int,
        label: String,
    ): PendingIntent {
        val intent = Intent(context, AlarmRingingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            putExtra(AlarmRingingService.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmRingingService.EXTRA_HOUR, hour)
            putExtra(AlarmRingingService.EXTRA_MINUTE, minute)
            putExtra(AlarmRingingService.EXTRA_LABEL, label)
        }
        return PendingIntent.getActivity(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun serviceAction(context: Context, action: String, alarmId: Long): PendingIntent {
        val intent = Intent(context, AlarmRingingService::class.java).apply {
            this.action = action
            putExtra(AlarmRingingService.EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getService(
            context,
            (action.hashCode() + alarmId.toInt()),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** Formats using the user's 12/24-hour system setting. */
    private fun formatTime(context: Context, hour: Int, minute: Int): String {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
        }
        return DateFormat.getTimeFormat(context).format(calendar.time)
    }
}
