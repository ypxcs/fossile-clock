package io.github.fossile.clock.ui.alarm

import android.media.RingtoneManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import io.github.fossile.clock.R
import io.github.fossile.clock.model.Alarm
import io.github.fossile.clock.model.AlarmSound
import io.github.fossile.clock.model.DaysOfWeek
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/** Human-readable repeat summary, e.g. "Weekdays", "Every day", "Mon, Thu". */
@Composable
fun repeatSummary(days: DaysOfWeek): String = when (days.mask) {
    DaysOfWeek.NONE -> stringResource(R.string.repeat_once)
    DaysOfWeek.MASK_ALL -> stringResource(R.string.repeat_every_day)
    DaysOfWeek.WEEKDAYS.mask -> stringResource(R.string.repeat_weekdays)
    DaysOfWeek.WEEKEND.mask -> stringResource(R.string.repeat_weekend)
    else -> days.days.joinToString(separator = ", ") { it.abbreviation() }
}

/** Label and repeat summary combined for the list row's supporting line. */
@Composable
fun alarmSecondaryText(alarm: Alarm): String =
    listOfNotNull(alarm.label.takeIf { it.isNotBlank() }, repeatSummary(alarm.days))
        .joinToString(separator = " · ")

/**
 * Display name for a stored ringtone value. Custom sounds are resolved through
 * [RingtoneManager] so no title has to be persisted alongside the URI.
 */
@Composable
fun rememberAlarmSoundTitle(ringtoneUri: String?): String {
    val context = LocalContext.current
    return when (val sound = AlarmSound.fromStored(ringtoneUri)) {
        AlarmSound.Default -> stringResource(R.string.alarm_sound_default)
        AlarmSound.Silent -> stringResource(R.string.alarm_sound_silent)
        is AlarmSound.Custom -> {
            val resolved = remember(context, sound.uri) {
                runCatching {
                    RingtoneManager.getRingtone(context, sound.uri.toUri())
                        ?.getTitle(context)
                }.getOrNull()?.takeIf { it.isNotBlank() }
            }
            resolved ?: stringResource(R.string.alarm_sound_unknown)
        }
    }
}

private fun DayOfWeek.abbreviation(): String =
    getDisplayName(TextStyle.SHORT, Locale.getDefault())
