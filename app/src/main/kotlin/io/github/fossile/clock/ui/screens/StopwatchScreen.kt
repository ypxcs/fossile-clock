package io.github.fossile.clock.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.fossile.clock.R
import io.github.fossile.clock.model.StopwatchAction
import io.github.fossile.clock.model.StopwatchSession
import io.github.fossile.clock.ui.rememberAppContainer
import io.github.fossile.clock.ui.stopwatch.StopwatchUiState
import io.github.fossile.clock.ui.stopwatch.StopwatchViewModel
import io.github.fossile.clock.ui.stopwatch.formatStopwatchDuration

@Composable
fun StopwatchScreen() {
    val container = rememberAppContainer()
    val viewModel: StopwatchViewModel = viewModel(factory = StopwatchViewModel.factory(container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hasWriteError by viewModel.hasWriteError.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (val uiState = state) {
            StopwatchUiState.Loading -> item {
                CircularProgressIndicator()
            }

            StopwatchUiState.LoadFailed -> {
                item { Text(stringResource(R.string.stopwatch_load_failed)) }
                item {
                    Button(onClick = viewModel::retryLoad, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.stopwatch_retry))
                    }
                }
            }

            is StopwatchUiState.Ready -> {
                val session = uiState.session
                item { StopwatchReadout(session) }
                item { StopwatchControls(session, viewModel::onAction) }
                if (hasWriteError) {
                    item {
                        Text(
                            text = stringResource(R.string.stopwatch_save_failed),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                if (session != null && session.splitsMillis.isNotEmpty()) {
                    item {
                        LapRow(
                            number = stringResource(R.string.stopwatch_lap_column),
                            duration = stringResource(R.string.stopwatch_duration_column),
                            split = stringResource(R.string.stopwatch_split_column),
                        )
                    }
                    items(
                        count = session.splitsMillis.size,
                        key = { reverseIndex -> session.splitsMillis.lastIndex - reverseIndex },
                    ) { reverseIndex ->
                        val index = session.splitsMillis.lastIndex - reverseIndex
                        val locale = LocalConfiguration.current.locales[0]
                        val duration = formatStopwatchDuration(session.lapDuration(index), locale)
                        val split = formatStopwatchDuration(session.splitsMillis[index], locale)
                        val description = stringResource(
                            R.string.stopwatch_lap_description, index + 1, duration, split,
                        )
                        LapRow(
                            number = stringResource(R.string.stopwatch_lap_number, index + 1),
                            duration = duration,
                            split = split,
                            modifier = Modifier.clearAndSetSemantics { contentDescription = description },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StopwatchReadout(session: StopwatchSession?) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var now by remember(session) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(session?.isRunning, lifecycle) {
        if (session?.isRunning != true) return@LaunchedEffect
        // The timestamps measure the interval; frame callbacks only refresh the visible readout.
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            now = SystemClock.elapsedRealtime()
            while (true) withFrameNanos { now = SystemClock.elapsedRealtime() }
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    Text(
        text = formatStopwatchDuration(session?.elapsedAt(now) ?: 0L, locale),
        style = MaterialTheme.typography.displaySmall,
        fontFamily = FontFamily.Monospace,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun StopwatchControls(session: StopwatchSession?, onAction: (StopwatchAction) -> Unit) {
    val (primaryAction, primaryLabel) = when {
        session == null -> StopwatchAction.Start to R.string.stopwatch_start
        session.isRunning -> StopwatchAction.Pause to R.string.stopwatch_pause
        else -> StopwatchAction.Resume to R.string.stopwatch_resume
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Button(
            onClick = { onAction(primaryAction) },
            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
        ) {
            Text(stringResource(primaryLabel))
        }
        if (session != null) {
            val running = session.isRunning
            FilledTonalButton(
                onClick = { onAction(if (running) StopwatchAction.Lap else StopwatchAction.Reset) },
                modifier = Modifier.weight(1f).heightIn(min = 56.dp),
            ) {
                Text(stringResource(if (running) R.string.stopwatch_lap else R.string.stopwatch_reset))
            }
        }
    }
}

@Composable
private fun LapRow(number: String, duration: String, split: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val style = MaterialTheme.typography.bodyMedium
        Text(number, Modifier.weight(1f), style = style)
        Text(duration, Modifier.weight(2f), style = style, textAlign = TextAlign.End)
        Text(split, Modifier.weight(2f), style = style, textAlign = TextAlign.End)
    }
}
