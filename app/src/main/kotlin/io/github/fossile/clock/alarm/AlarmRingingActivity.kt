package io.github.fossile.clock.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.fossile.clock.R
import io.github.fossile.clock.model.Alarm
import io.github.fossile.clock.ui.theme.FossileClockTheme
import java.util.Calendar

/**
 * Full-screen alert shown when an alarm fires, over the lock screen when the system
 * allows it. Stop/Snooze are sent to [AlarmRingingService]; the activity closes
 * itself when the service reports the ringing has ended.
 */
class AlarmRingingActivity : ComponentActivity() {

    private val ringingStoppedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AlarmRingingService.ACTION_RINGING_STOPPED) dismiss()
        }
    }

    private var receiverRegistered = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Launched from a full-screen intent, possibly with the screen off and the
        // device locked, so turn the screen on and show over the keyguard.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val alarmId = intent.getLongExtra(AlarmRingingService.EXTRA_ALARM_ID, Alarm.NO_ID)
        if (alarmId == Alarm.NO_ID) {
            finish()
            return
        }
        val hour = intent.getIntExtra(AlarmRingingService.EXTRA_HOUR, 0)
        val minute = intent.getIntExtra(AlarmRingingService.EXTRA_MINUTE, 0)
        val label = intent.getStringExtra(AlarmRingingService.EXTRA_LABEL).orEmpty()

        setContent {
            FossileClockTheme {
                RingingScreen(
                    hour = hour,
                    minute = minute,
                    label = label,
                    onStop = { sendCommand(AlarmRingingService.ACTION_STOP) },
                    onSnooze = { sendCommand(AlarmRingingService.ACTION_SNOOZE) },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (receiverRegistered) return
        ContextCompat.registerReceiver(
            this,
            ringingStoppedReceiver,
            IntentFilter(AlarmRingingService.ACTION_RINGING_STOPPED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        receiverRegistered = true
    }

    override fun onStop() {
        if (receiverRegistered) {
            unregisterReceiver(ringingStoppedReceiver)
            receiverRegistered = false
        }
        super.onStop()
    }

    /**
     * Uses [startService] rather than `startForegroundService`: this activity is in
     * the foreground, and if the service has already stopped itself the command is
     * simply handled by a short-lived start instead of hitting the foreground
     * service start deadline.
     */
    private fun sendCommand(action: String) {
        val alarmId = intent.getLongExtra(AlarmRingingService.EXTRA_ALARM_ID, Alarm.NO_ID)
        startService(
            Intent(this, AlarmRingingService::class.java).apply {
                this.action = action
                putExtra(AlarmRingingService.EXTRA_ALARM_ID, alarmId)
            },
        )
        dismiss()
    }

    private fun dismiss() {
        if (!isFinishing) finishAndRemoveTask()
    }
}

@Composable
private fun RingingScreen(
    hour: Int,
    minute: Int,
    label: String,
    onStop: () -> Unit,
    onSnooze: () -> Unit,
) {
    val context = LocalContext.current
    val formattedTime = remember(hour, minute) {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
        }
        DateFormat.getTimeFormat(context).format(calendar.time)
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Edge-to-edge is enforced for the target SDK, so keep the buttons
                // clear of the system bars.
                .safeDrawingPadding()
                .padding(horizontal = 32.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = formattedTime,
                style = MaterialTheme.typography.displayLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = label.ifBlank { stringResource(R.string.alarm_ringing_default_label) },
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(48.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                FilledTonalButton(
                    onClick = onSnooze,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                ) {
                    Text(stringResource(R.string.alarm_action_snooze))
                }
                Button(
                    onClick = onStop,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                ) {
                    Text(stringResource(R.string.alarm_action_stop))
                }
            }
        }
    }
}
