package io.github.fossile.clock.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.fossile.clock.R
import io.github.fossile.clock.data.WorldClockCity
import io.github.fossile.clock.ui.clock.CityClockReading
import io.github.fossile.clock.ui.clock.LocalClockReading
import io.github.fossile.clock.ui.clock.WorldClockCityPicker
import io.github.fossile.clock.ui.clock.WorldClockUiState
import io.github.fossile.clock.ui.clock.WorldClockViewModel
import io.github.fossile.clock.ui.clock.rememberWorldClock
import io.github.fossile.clock.ui.clock.worldClockCityLocation
import io.github.fossile.clock.ui.components.TabAddAction
import io.github.fossile.clock.ui.components.TabLayout
import io.github.fossile.clock.ui.components.TabSpacing
import io.github.fossile.clock.ui.components.TimeReadout
import io.github.fossile.clock.ui.rememberAppContainer
import io.github.fossile.clock.ui.theme.tabTime
import kotlin.math.abs

@Composable
internal fun ClockScreen(
    showPicker: Boolean,
    onAddCityClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container = rememberAppContainer()
    val clock: WorldClockViewModel = viewModel(factory = WorldClockViewModel.factory(container))
    val uiState by clock.uiState.collectAsStateWithLifecycle()
    val hasWriteError by clock.hasWriteError.collectAsStateWithLifecycle()
    val ready = uiState as? WorldClockUiState.Ready

    if (showPicker) {
        when (val state = uiState) {
            is WorldClockUiState.Ready -> WorldClockCityPicker(
                cities = state.catalog,
                savedIds = state.savedIds,
                hasWriteError = hasWriteError,
                onAdd = { clock.setSaved(it, true) },
                modifier = modifier,
            )
            WorldClockUiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            WorldClockUiState.LoadFailed -> Box(modifier.padding(TabSpacing.Margin)) {
                WorldClockLoadError(clock::retryLoad)
            }
        }
        return
    }

    val savedCities = remember(ready) {
        ready?.catalog?.filter { it.id in ready.savedIds }.orEmpty()
    }
    val reading = rememberWorldClock(savedCities)

    TabLayout(
        modifier = modifier,
        actions = if (ready != null) ({
            TabAddAction(stringResource(R.string.world_clock_add_city), onAddCityClick)
        }) else null,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(TabSpacing.Margin),
            verticalArrangement = Arrangement.spacedBy(TabSpacing.Gap),
        ) {
            item { LocalClockHeader(reading.local) }
            item {
                Text(
                    text = stringResource(R.string.world_clock_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = TabSpacing.Section),
                )
            }
            when (uiState) {
                WorldClockUiState.Loading -> item { CircularProgressIndicator() }
                WorldClockUiState.LoadFailed -> item { WorldClockLoadError(clock::retryLoad) }
                is WorldClockUiState.Ready -> {
                    if (savedCities.isEmpty()) item {
                        Text(
                            text = stringResource(R.string.world_clock_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (hasWriteError) item {
                        Text(
                            text = stringResource(R.string.world_clock_save_failed),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    items(savedCities, key = { it.id }) { city ->
                        HorizontalDivider()
                        WorldClockRow(city, reading.cities.getValue(city.id)) { clock.setSaved(city, false) }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorldClockLoadError(onRetry: () -> Unit) {
    Column {
        Text(stringResource(R.string.world_clock_load_failed))
        TextButton(onClick = onRetry) { Text(stringResource(R.string.world_clock_retry)) }
    }
}

@Composable
private fun LocalClockHeader(reading: LocalClockReading) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TabSpacing.Gap),
    ) {
        TimeReadout(reading.time)
        Text(
            text = reading.date,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun WorldClockRow(city: WorldClockCity, reading: CityClockReading, onRemove: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val difference = reading.dayDifference
    val dayLabel = if (difference == 0) null else {
        val count = abs(difference)
        pluralStringResource(
            if (difference > 0) R.plurals.world_clock_days_ahead else R.plurals.world_clock_days_behind,
            count,
            count,
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = TabSpacing.Gap),
        horizontalArrangement = Arrangement.spacedBy(TabSpacing.Gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(city.name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = worldClockCityLocation(city, locale),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            Text(reading.time, style = MaterialTheme.typography.tabTime, textAlign = TextAlign.End)
            if (dayLabel != null) {
                Text(dayLabel, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End)
            }
        }
        IconButton(onClick = onRemove) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.world_clock_remove, city.name),
            )
        }
    }
}
