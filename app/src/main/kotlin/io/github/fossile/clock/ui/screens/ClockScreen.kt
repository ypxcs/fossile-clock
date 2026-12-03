package io.github.fossile.clock.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
import io.github.fossile.clock.ui.rememberAppContainer
import kotlin.math.abs

@Composable
fun ClockScreen(modifier: Modifier = Modifier) {
    val container = rememberAppContainer()
    val clock: WorldClockViewModel = viewModel(factory = WorldClockViewModel.factory(container))
    val uiState by clock.uiState.collectAsStateWithLifecycle()
    val hasWriteError by clock.hasWriteError.collectAsStateWithLifecycle()
    val ready = uiState as? WorldClockUiState.Ready
    var showPicker by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showPicker && ready != null) { showPicker = false }

    if (showPicker && ready != null) {
        WorldClockCityPicker(
            cities = ready.catalog,
            savedIds = ready.savedIds,
            hasWriteError = hasWriteError,
            onAdd = { clock.setSaved(it, true) },
            onBack = { showPicker = false },
            modifier = modifier,
        )
        return
    }

    val savedCities = remember(ready) {
        ready?.catalog?.filter { it.id in ready.savedIds }.orEmpty()
    }
    val reading = rememberWorldClock(savedCities)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { LocalClockHeader(reading.local) }
        item {
            Text(
                text = stringResource(R.string.world_clock_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp),
            )
        }
        when (uiState) {
            WorldClockUiState.Loading -> item {
                CircularProgressIndicator(Modifier.padding(horizontal = 24.dp))
            }
            WorldClockUiState.LoadFailed -> item {
                Column(Modifier.padding(horizontal = 24.dp)) {
                    Text(stringResource(R.string.world_clock_load_failed))
                    TextButton(onClick = clock::retryLoad) {
                        Text(stringResource(R.string.world_clock_retry))
                    }
                }
            }
            is WorldClockUiState.Ready -> {
                if (savedCities.isEmpty()) item {
                    Text(
                        text = stringResource(R.string.world_clock_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                }
                item {
                    Button(onClick = { showPicker = true }, modifier = Modifier.padding(horizontal = 24.dp)) {
                        Text(stringResource(R.string.world_clock_add_city))
                    }
                }
                if (hasWriteError) item {
                    Text(
                        text = stringResource(R.string.world_clock_save_failed),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                }
                items(savedCities, key = { it.id }) { city ->
                    WorldClockRow(city, reading.cities.getValue(city.id)) { clock.setSaved(city, false) }
                }
            }
        }
    }
}

@Composable
private fun LocalClockHeader(reading: LocalClockReading) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = reading.time,
            style = MaterialTheme.typography.displayLarge,
            textAlign = TextAlign.Center,
        )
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
    ListItem(
        headlineContent = {
            Column {
                Text(city.name)
                Text(reading.time, style = MaterialTheme.typography.titleLarge)
            }
        },
        overlineContent = { Text(worldClockCityLocation(city, locale)) },
        supportingContent = if (dayLabel != null) ({ Text(dayLabel) }) else null,
        trailingContent = {
            IconButton(onClick = onRemove) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.world_clock_remove, city.name),
                )
            }
        },
    )
}
