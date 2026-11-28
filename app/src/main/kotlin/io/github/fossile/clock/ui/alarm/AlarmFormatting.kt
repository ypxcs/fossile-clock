package io.github.fossile.clock.ui.alarm

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.fossile.clock.R
import io.github.fossile.clock.model.Alarm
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

private fun DayOfWeek.abbreviation(): String =
    getDisplayName(TextStyle.SHORT, Locale.getDefault())
