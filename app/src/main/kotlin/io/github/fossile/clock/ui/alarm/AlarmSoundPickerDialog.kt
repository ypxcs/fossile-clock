package io.github.fossile.clock.ui.alarm

import android.content.Context
import android.media.MediaPlayer
import android.media.RingtoneManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.fossile.clock.R
import io.github.fossile.clock.alarm.AlarmSoundPlayer
import io.github.fossile.clock.model.AlarmSound
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class SoundOption(val title: String, val sound: AlarmSound)

/**
 * Picks an alarm's sound: the device default, "Silent" and the system alarm sounds.
 * Selecting a row previews it.
 *
 * Only ringtone-style media is listed, which Android lets any app read without a
 * storage permission, so this dialog needs no permission of its own.
 */
@Composable
fun AlarmSoundPickerDialog(
    current: AlarmSound,
    onDismiss: () -> Unit,
    onConfirm: (AlarmSound) -> Unit,
) {
    val context = LocalContext.current
    var selected by remember(current) { mutableStateOf(current) }
    var previewPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    val fixedOptions = listOf(
        SoundOption(stringResource(R.string.alarm_sound_default), AlarmSound.Default),
        SoundOption(stringResource(R.string.alarm_sound_silent), AlarmSound.Silent),
    )
    // The ringtone list is a content-provider query, so keep it off the main thread.
    val systemOptions by produceState(initialValue = emptyList<SoundOption>(), context) {
        value = withContext(Dispatchers.IO) { loadSystemSounds(context) }
    }

    DisposableEffect(Unit) {
        onDispose { AlarmSoundPlayer.release(previewPlayer) }
    }

    fun preview(sound: AlarmSound) {
        AlarmSoundPlayer.release(previewPlayer)
        previewPlayer = sound.playbackCandidates(defaultAlarmUri())
            .firstNotNullOfOrNull { AlarmSoundPlayer.open(context, it) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.alarm_sound_picker_title)) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
                    .selectableGroup(),
            ) {
                (fixedOptions + systemOptions).forEach { option ->
                    SoundRow(
                        title = option.title,
                        selected = option.sound == selected,
                        onSelect = {
                            selected = option.sound
                            preview(option.sound)
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selected) }) {
                Text(stringResource(R.string.action_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun SoundRow(
    title: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 4.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(
            text = title,
            modifier = Modifier.padding(start = 12.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

/** Ringtone-style sounds; the one behind "Default" is skipped to avoid a duplicate. */
private fun loadSystemSounds(context: Context): List<SoundOption> {
    val manager = RingtoneManager(context).apply { setType(RingtoneManager.TYPE_ALARM) }
    val actualDefault = runCatching {
        RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)
    }.getOrNull()

    val cursor = runCatching { manager.cursor }.getOrNull() ?: return emptyList()
    val options = mutableListOf<SoundOption>()
    try {
        while (cursor.moveToNext()) {
            val uri = manager.getRingtoneUri(cursor.position)?.toString() ?: continue
            if (uri == actualDefault?.toString()) continue
            val title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX).orEmpty()
            options += SoundOption(title.ifBlank { uri }, AlarmSound.Custom(uri))
        }
    } catch (_: SecurityException) {
        // Some OEM builds restrict the ringtone list; Default and Silent still work.
    } finally {
        cursor.close()
    }
    return options
}

private fun defaultAlarmUri(): String? =
    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.toString()
        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)?.toString()