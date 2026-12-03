package io.github.fossile.clock.ui.timer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.fossile.clock.R
import io.github.fossile.clock.model.TimerState
import io.github.fossile.clock.model.progressAt
import io.github.fossile.clock.model.remainingAt
import io.github.fossile.clock.timer.formatTimerDuration
import io.github.fossile.clock.ui.components.TabAction
import io.github.fossile.clock.ui.components.TabActions
import io.github.fossile.clock.ui.components.TabLayout
import io.github.fossile.clock.ui.components.TabSpacing
import io.github.fossile.clock.ui.components.TimeReadout
import io.github.fossile.clock.ui.rememberAppContainer
import io.github.fossile.clock.ui.theme.tabTime
import kotlinx.coroutines.delay

private const val TICK_INTERVAL_MILLIS = 500L
private val PRESET_MINUTES = listOf(1L, 5L, 10L, 15L, 30L)

@Composable
fun TimerRoute() {
    val container = rememberAppContainer()
    val viewModel: TimerViewModel = viewModel(factory = TimerViewModel.factory(container))
    TimerScreen(viewModel = viewModel)
}

@Composable
internal fun TimerScreen(viewModel: TimerViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val timer = state.timer

    // The visible countdown is derived from the stored end instant on every tick, so
    // it stays correct across recomposition and process recreation, and there is no
    // ticking state to keep in sync.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val isRunning = timer is TimerState.Running
    LaunchedEffect(isRunning) {
        if (!isRunning) return@LaunchedEffect
        while (true) {
            now = System.currentTimeMillis()
            delay(TICK_INTERVAL_MILLIS)
        }
    }

    when (timer) {
        TimerState.Idle -> TimerSetup(
            state = state,
            onHoursChange = viewModel::setHours,
            onMinutesChange = viewModel::setMinutes,
            onSecondsChange = viewModel::setSeconds,
            onPreset = viewModel::applyPreset,
            onStart = viewModel::start,
        )

        is TimerState.Running -> TimerActive(
            remainingText = formatTimerDuration(timer.remainingAt(now)),
            progress = timer.progressAt(now),
            running = true,
            onPrimary = viewModel::pause,
            onCancel = viewModel::cancel,
        )

        is TimerState.Paused -> TimerActive(
            remainingText = formatTimerDuration(timer.remainingMillis),
            progress = timer.progressAt(now),
            running = false,
            onPrimary = viewModel::resume,
            onCancel = viewModel::cancel,
        )
    }
}

@Composable
private fun TimerSetup(
    state: TimerUiState,
    onHoursChange: (String) -> Unit,
    onMinutesChange: (String) -> Unit,
    onSecondsChange: (String) -> Unit,
    onPreset: (Long) -> Unit,
    onStart: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    TabLayout(
        modifier = Modifier.imePadding(),
        actions = {
            TabActions(
                TabAction(
                    label = stringResource(R.string.timer_start),
                    onClick = {
                        focusManager.clearFocus()
                        onStart()
                    },
                    enabled = state.canStart,
                ),
            )
        },
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(TabSpacing.Margin),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TabSpacing.Section, Alignment.CenterVertically),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TabSpacing.Gap),
            ) {
                DurationField(
                    value = state.hours,
                    onValueChange = onHoursChange,
                    label = stringResource(R.string.timer_input_hours),
                    unit = stringResource(R.string.timer_unit_hours),
                    imeAction = ImeAction.Next,
                    modifier = Modifier.weight(1f),
                )
                DurationField(
                    value = state.minutes,
                    onValueChange = onMinutesChange,
                    label = stringResource(R.string.timer_input_minutes),
                    unit = stringResource(R.string.timer_unit_minutes),
                    imeAction = ImeAction.Next,
                    modifier = Modifier.weight(1f),
                )
                DurationField(
                    value = state.seconds,
                    onValueChange = onSecondsChange,
                    label = stringResource(R.string.timer_input_seconds),
                    unit = stringResource(R.string.timer_unit_seconds),
                    imeAction = ImeAction.Done,
                    modifier = Modifier.weight(1f),
                )
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TabSpacing.Gap, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(TabSpacing.Gap),
            ) {
                PRESET_MINUTES.forEach { minutes ->
                    AssistChip(
                        onClick = { onPreset(minutes) },
                        label = { Text(stringResource(R.string.timer_preset_minutes, minutes.toInt())) },
                        shape = CircleShape,
                    )
                }
            }
        }
    }
}

@Composable
private fun DurationField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    unit: String,
    imeAction: ImeAction,
    modifier: Modifier = Modifier,
) {
    val numberStyle = MaterialTheme.typography.tabTime.copy(textAlign = TextAlign.Center)
    val locale = LocalConfiguration.current.locales[0]
    val focusManager = LocalFocusManager.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TabSpacing.Gap),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            placeholder = {
                Text(
                    text = String.format(locale, "%02d", 0),
                    style = numberStyle,
                    modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            textStyle = numberStyle,
        )
        Text(
            text = unit,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

@Composable
private fun TimerActive(
    remainingText: String,
    progress: Float,
    running: Boolean,
    onPrimary: () -> Unit,
    onCancel: () -> Unit,
) {
    TabLayout(
        actions = {
            TabActions(
                primary = TabAction(
                    stringResource(if (running) R.string.timer_action_pause else R.string.timer_action_resume),
                    onPrimary,
                ),
                secondary = TabAction(stringResource(R.string.timer_action_cancel), onCancel),
            )
        },
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(TabSpacing.Margin),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TabSpacing.Margin, Alignment.CenterVertically),
        ) {
            TimeReadout(remainingText)
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            Text(
                text = stringResource(if (running) R.string.timer_running_label else R.string.timer_paused_label),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
