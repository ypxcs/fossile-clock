package io.github.fossile.clock.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.fossile.clock.R
import io.github.fossile.clock.model.StopwatchAction
import io.github.fossile.clock.model.StopwatchSession
import io.github.fossile.clock.ui.components.TabAction
import io.github.fossile.clock.ui.components.TabActions
import io.github.fossile.clock.ui.components.TabLayout
import io.github.fossile.clock.ui.components.TabSpacing
import io.github.fossile.clock.ui.components.TimeReadout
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

    when (val uiState = state) {
        StopwatchUiState.Loading -> TabLayout {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        StopwatchUiState.LoadFailed -> TabLayout(
            actions = { TabActions(TabAction(stringResource(R.string.stopwatch_retry), viewModel::retryLoad)) },
        ) {
            Box(Modifier.fillMaxSize().padding(TabSpacing.Margin), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.stopwatch_load_failed), textAlign = TextAlign.Center)
            }
        }

        is StopwatchUiState.Ready -> {
            val session = uiState.session
            TabLayout(actions = { StopwatchControls(session, viewModel::onAction) }) {
                val body = Modifier.fillMaxSize()
                Column(
                    modifier = (if (session == null) body.verticalScroll(rememberScrollState()) else body)
                        .padding(TabSpacing.Margin),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(
                        TabSpacing.Margin, if (session == null) Alignment.CenterVertically else Alignment.Top,
                    ),
                ) {
                    StopwatchReadout(session)
                    if (hasWriteError) {
                        Text(
                            text = stringResource(R.string.stopwatch_save_failed),
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (session != null && session.splitsMillis.isNotEmpty()) {
                        StopwatchLaps(session, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun StopwatchLaps(session: StopwatchSession, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(TabSpacing.Gap)) {
        item {
            LapRow(
                number = stringResource(R.string.stopwatch_lap_column),
                duration = stringResource(R.string.stopwatch_duration_column),
                split = stringResource(R.string.stopwatch_split_column),
            )
            HorizontalDivider(Modifier.padding(top = TabSpacing.Gap))
        }
        items(
            count = session.splitsMillis.size,
            key = { reverseIndex -> session.splitsMillis.lastIndex - reverseIndex },
        ) { reverseIndex ->
            val index = session.splitsMillis.lastIndex - reverseIndex
            val duration = formatStopwatchDuration(session.lapDuration(index), locale)
            val split = formatStopwatchDuration(session.splitsMillis[index], locale)
            val description = stringResource(R.string.stopwatch_lap_description, index + 1, duration, split)
            LapRow(
                number = stringResource(R.string.stopwatch_lap_number, index + 1),
                duration = duration,
                split = split,
                modifier = Modifier.clearAndSetSemantics { contentDescription = description },
            )
        }
    }
}

@Composable
private fun StopwatchReadout(session: StopwatchSession?) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val startedAt = session?.startedAtMillis
    // A lap changes the session snapshot, but the ticker must keep writing to the same state.
    var now by remember(startedAt, lifecycle) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(startedAt, lifecycle) {
        if (startedAt == null) return@LaunchedEffect
        // The timestamps measure the interval; frame callbacks only refresh the visible readout.
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            now = SystemClock.elapsedRealtime()
            while (true) withFrameNanos { now = SystemClock.elapsedRealtime() }
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    TimeReadout(formatStopwatchDuration(session?.elapsedAt(now) ?: 0L, locale))
}

@Composable
private fun StopwatchControls(session: StopwatchSession?, onAction: (StopwatchAction) -> Unit) {
    val (primaryAction, primaryLabel) = when {
        session == null -> StopwatchAction.Start to R.string.stopwatch_start
        session.isRunning -> StopwatchAction.Pause to R.string.stopwatch_pause
        else -> StopwatchAction.Resume to R.string.stopwatch_resume
    }
    val secondary = when {
        session == null -> null
        session.isRunning -> TabAction(stringResource(R.string.stopwatch_lap), { onAction(StopwatchAction.Lap) })
        else -> TabAction(stringResource(R.string.stopwatch_reset), { onAction(StopwatchAction.Reset) })
    }
    TabActions(
        primary = TabAction(stringResource(primaryLabel), { onAction(primaryAction) }),
        secondary = secondary,
    )
}

@Composable
private fun LapRow(number: String, duration: String, split: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(TabSpacing.Gap)) {
        val style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
        Text(number, Modifier.weight(1f), style = style)
        Text(duration, Modifier.weight(2f), style = style, textAlign = TextAlign.End)
        Text(split, Modifier.weight(2f), style = style, textAlign = TextAlign.End)
    }
}
