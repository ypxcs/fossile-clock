package io.github.fossile.clock.ui.alarm

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.fossile.clock.R
import io.github.fossile.clock.model.Alarm
import io.github.fossile.clock.ui.rememberAppContainer
import io.github.fossile.clock.ui.screens.PlaceholderScreen
import io.github.fossile.clock.ui.util.rememberTimeFormatter

@Composable
fun AlarmListRoute(
    onAddAlarm: () -> Unit,
    onEditAlarm: (Long) -> Unit,
) {
    val container = rememberAppContainer()
    val viewModel: AlarmListViewModel = viewModel(factory = AlarmListViewModel.factory(container))
    AlarmListScreen(
        viewModel = viewModel,
        onAddAlarm = onAddAlarm,
        onEditAlarm = onEditAlarm,
    )
}

@Composable
internal fun AlarmListScreen(
    viewModel: AlarmListViewModel,
    onAddAlarm: () -> Unit,
    onEditAlarm: (Long) -> Unit,
) {
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val use24HourFormat by viewModel.use24HourFormat.collectAsStateWithLifecycle()
    val formatTime = rememberTimeFormatter(use24HourFormat)

    var alarmPendingDeletion by remember { mutableStateOf<Alarm?>(null) }

    Scaffold(
        // Window insets are already applied by the app-level Scaffold that hosts the
        // NavHost; zeroing them here avoids double system-bar padding.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = onAddAlarm) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.action_add_alarm),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
        ) {
            FullScreenIntentBanner()
            if (alarms.isEmpty()) {
                PlaceholderScreen(
                    title = stringResource(R.string.tab_alarm),
                    description = stringResource(R.string.alarm_list_empty_description),
                    iconRes = R.drawable.ic_tab_alarm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        bottom = innerPadding.calculateBottomPadding() + 88.dp,
                    ),
                ) {
                    items(items = alarms, key = { it.id }) { alarm ->
                        AlarmRow(
                            alarm = alarm,
                            timeText = formatTime(alarm.hour, alarm.minute),
                            onToggleEnabled = { viewModel.setEnabled(alarm.id, it) },
                            onClick = { onEditAlarm(alarm.id) },
                            onDelete = { alarmPendingDeletion = alarm },
                        )
                        HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    }
                }
            }
        }
    }

    alarmPendingDeletion?.let { alarm ->
        DeleteAlarmDialog(
            onConfirm = {
                viewModel.delete(alarm.id)
                alarmPendingDeletion = null
            },
            onDismiss = { alarmPendingDeletion = null },
        )
    }
}

@Composable
private fun AlarmRow(
    alarm: Alarm,
    timeText: String,
    onToggleEnabled: (Boolean) -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = {
            Text(
                text = timeText,
                style = MaterialTheme.typography.displaySmall,
                color = if (alarm.enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        },
        supportingContent = {
            Text(
                text = alarmSecondaryText(alarm),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = alarm.enabled, onCheckedChange = onToggleEnabled)
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_more_vert),
                            contentDescription = stringResource(R.string.action_more),
                        )
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_delete)) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            },
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun DeleteAlarmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_alarm_title)) },
        text = { Text(stringResource(R.string.delete_alarm_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.action_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
