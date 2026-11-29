package io.github.fossile.clock.ui.timer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.fossile.clock.R
import io.github.fossile.clock.model.TimerState
import io.github.fossile.clock.model.progressAt
import io.github.fossile.clock.model.remainingAt
import io.github.fossile.clock.timer.formatTimerDuration
import io.github.fossile.clock.ui.rememberAppContainer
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DurationField(
                value = state.hours,
                onValueChange = onHoursChange,
                label = stringResource(R.string.timer_input_hours),
                modifier = Modifier.weight(1f),
            )
            DurationField(
                value = state.minutes,
                onValueChange = onMinutesChange,
                label = stringResource(R.string.timer_input_minutes),
                modifier = Modifier.weight(1f),
            )
            DurationField(
                value = state.seconds,
                onValueChange = onSecondsChange,
                label = stringResource(R.string.timer_input_seconds),
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PRESET_MINUTES.forEach { minutes ->
                AssistChip(
                    onClick = { onPreset(minutes) },
                    label = { Text(stringResource(R.string.timer_preset_minutes, minutes.toInt())) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(Modifier.height(32.dp))

        Button(
            onClick = onStart,
            enabled = state.canStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
        ) {
            Text(stringResource(R.string.timer_start))
        }
    }
}

@Composable
private fun DurationField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        textStyle = MaterialTheme.typography.headlineSmall.copy(textAlign = TextAlign.Center),
    )
}

@Composable
private fun TimerActive(
    remainingText: String,
    progress: Float,
    running: Boolean,
    onPrimary: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = remainingText,
            style = MaterialTheme.typography.displayLarge,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(24.dp))

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = stringResource(
                if (running) R.string.timer_running_label else R.string.timer_paused_label,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(48.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FilledTonalButton(
                onClick = onPrimary,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
            ) {
                Text(
                    stringResource(
                        if (running) R.string.timer_action_pause else R.string.timer_action_resume,
                    ),
                )
            }
            Button(
                onClick = onCancel,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
            ) {
                Text(stringResource(R.string.timer_action_cancel))
            }
        }
    }
}
