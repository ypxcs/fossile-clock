package io.github.fossile.clock.ui.alarm

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.fossile.clock.R
import io.github.fossile.clock.model.AlarmSound
import io.github.fossile.clock.model.DaysOfWeek
import io.github.fossile.clock.ui.components.TabSpacing
import io.github.fossile.clock.ui.rememberAppContainer
import io.github.fossile.clock.ui.util.rememberTimeFormatter
import java.time.DayOfWeek
import java.time.format.TextStyle

@Composable
fun AlarmEditRoute(
    alarmId: Long,
    onDone: () -> Unit,
) {
    val container = rememberAppContainer()
    val viewModel: AlarmEditViewModel = viewModel(factory = AlarmEditViewModel.factory(container, alarmId))
    AlarmEditScreen(viewModel = viewModel, onDone = onDone)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AlarmEditScreen(
    viewModel: AlarmEditViewModel,
    onDone: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val formatTime = rememberTimeFormatter()
    var showTimePicker by remember { mutableStateOf(false) }
    var showSoundPicker by remember { mutableStateOf(false) }
    var showSnoozePicker by remember { mutableStateOf(false) }
    var showDeleteConfirmation by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (state.isNew) R.string.alarm_edit_new_title else R.string.alarm_edit_title,
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.action_cancel),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            if (state.isLoaded) {
                ExtendedFloatingActionButton(
                    onClick = { viewModel.save(onSaved = onDone) },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                        )
                    },
                    text = { Text(stringResource(R.string.action_save)) },
                )
            }
        },
    ) { innerPadding ->
        if (!state.isLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TextButton(onClick = { showTimePicker = true }) {
                Text(
                    text = formatTime(state.hour, state.minute),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(Modifier.height(8.dp))

            RepeatDaySelector(selected = state.days, onToggle = viewModel::toggleDay)

            Spacer(Modifier.height(24.dp))

            OutlinedTextField(
                value = state.label,
                onValueChange = viewModel::setLabel,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.alarm_label)) },
                singleLine = true,
            )

            Spacer(Modifier.height(16.dp))

            AlarmOptionRow(
                title = stringResource(R.string.alarm_vibrate),
                trailing = {
                    Switch(checked = state.vibrate, onCheckedChange = viewModel::setVibrate)
                },
            )
            AlarmOptionRow(
                title = stringResource(R.string.alarm_sound),
                subtitle = rememberAlarmSoundTitle(state.ringtoneUri),
                onClick = { showSoundPicker = true },
            )
            AlarmOptionRow(
                title = stringResource(R.string.alarm_snooze),
                subtitle = pluralStringResource(
                    R.plurals.snooze_minutes,
                    state.snoozeMinutes,
                    state.snoozeMinutes,
                ),
                onClick = { showSnoozePicker = true },
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.alarm_enabled),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Switch(checked = state.enabled, onCheckedChange = viewModel::setEnabled)
            }

            if (!state.isNew) {
                Spacer(Modifier.height(TabSpacing.Section))
                Button(
                    onClick = { showDeleteConfirmation = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                ) {
                    Text(stringResource(R.string.delete_alarm_action))
                }
            }

            Spacer(Modifier.height(96.dp))
        }
    }

    if (showTimePicker) {
        AlarmTimePickerDialog(
            initialHour = state.hour,
            initialMinute = state.minute,
            onDismiss = { showTimePicker = false },
            onConfirm = { hour, minute ->
                viewModel.setHour(hour)
                viewModel.setMinute(minute)
                showTimePicker = false
            },
        )
    }

    if (showSoundPicker) {
        AlarmSoundPickerDialog(
            current = AlarmSound.fromStored(state.ringtoneUri),
            onDismiss = { showSoundPicker = false },
            onConfirm = { sound ->
                viewModel.setRingtone(sound)
                showSoundPicker = false
            },
        )
    }

    if (showSnoozePicker) {
        SnoozeDurationDialog(
            currentMinutes = state.snoozeMinutes,
            onDismiss = { showSnoozePicker = false },
            onConfirm = { minutes ->
                viewModel.setSnoozeMinutes(minutes)
                showSnoozePicker = false
            },
        )
    }

    if (showDeleteConfirmation && state.isLoaded && !state.isNew) {
        DeleteAlarmDialog(
            onConfirm = {
                showDeleteConfirmation = false
                viewModel.delete(onDeleted = onDone)
            },
            onDismiss = { showDeleteConfirmation = false },
        )
    }
}

/**
 * One settings row in the editor. Rows with an [onClick] open a dialog; [trailing]
 * holds an inline control such as the vibrate switch.
 */
@Composable
private fun AlarmOptionRow(
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    ListItem(
        modifier = if (onClick != null) {
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
        } else {
            Modifier.fillMaxWidth()
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = { Text(title) },
        supportingContent = if (subtitle == null) null else {
            { Text(text = subtitle) }
        },
        trailingContent = trailing,
    )
}

@Composable
private fun RepeatDaySelector(
    selected: DaysOfWeek,
    onToggle: (DayOfWeek) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val daySize = 48.dp
    val dayGap = 4.dp
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.repeat_label),
            style = MaterialTheme.typography.titleSmall,
        )
        Spacer(Modifier.height(8.dp))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val dayCount = DayOfWeek.entries.size
            val fitsOneRow = maxWidth >= daySize * dayCount + dayGap * (dayCount - 1)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = if (fitsOneRow) dayCount else 4,
                horizontalArrangement = Arrangement.spacedBy(dayGap, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(dayGap),
            ) {
                DayOfWeek.entries.forEach { day ->
                    val checked = selected.contains(day)
                    val fullName = day.getDisplayName(TextStyle.FULL, locale)
                    val colors = MaterialTheme.colorScheme
                    Surface(
                        modifier = Modifier.size(daySize).clip(CircleShape)
                            .toggleable(checked, role = Role.Checkbox, onValueChange = { onToggle(day) })
                            .semantics { contentDescription = fullName },
                        shape = CircleShape,
                        color = if (checked) colors.primary else colors.surface,
                        contentColor = if (checked) colors.onPrimary else colors.onSurface,
                        border = if (checked) null else BorderStroke(1.dp, colors.outline),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                day.getDisplayName(TextStyle.NARROW, locale),
                                modifier = Modifier.clearAndSetSemantics {},
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}
