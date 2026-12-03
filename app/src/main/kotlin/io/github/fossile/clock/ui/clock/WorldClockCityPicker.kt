package io.github.fossile.clock.ui.clock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.fossile.clock.R
import io.github.fossile.clock.data.WorldClockCity
import io.github.fossile.clock.data.searchWorldClockCities
import io.github.fossile.clock.ui.components.TabLayout
import io.github.fossile.clock.ui.components.TabSpacing
import java.util.Locale

@Composable
internal fun WorldClockCityPicker(
    cities: List<WorldClockCity>,
    savedIds: Set<String>,
    hasWriteError: Boolean,
    onAdd: (WorldClockCity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val locale = LocalConfiguration.current.locales[0]
    val results = remember(cities, query, locale) { searchWorldClockCities(cities, query, locale) }

    TabLayout(modifier = modifier.imePadding()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(top = TabSpacing.Margin),
            verticalArrangement = Arrangement.spacedBy(TabSpacing.Gap),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(R.string.world_clock_search)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = TabSpacing.Margin),
            )
            if (hasWriteError) {
                Text(
                    text = stringResource(R.string.world_clock_save_failed),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = TabSpacing.Margin),
                )
            }
            LazyColumn(contentPadding = PaddingValues(bottom = TabSpacing.Margin)) {
                if (results.isEmpty()) item {
                    Text(
                        text = stringResource(R.string.world_clock_no_results),
                        modifier = Modifier.padding(horizontal = TabSpacing.Margin, vertical = TabSpacing.Gap),
                    )
                }
                items(results, key = { it.id }) { city ->
                    ListItem(
                        headlineContent = { Text(city.name) },
                        supportingContent = { Text(worldClockCityLocation(city, locale)) },
                        trailingContent = {
                            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                if (city.id in savedIds) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_check),
                                        contentDescription = stringResource(R.string.world_clock_added, city.name),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                } else {
                                    IconButton(onClick = { onAdd(city) }) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_add),
                                            contentDescription = stringResource(R.string.world_clock_add_named_city, city.name),
                                        )
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun worldClockCityLocation(city: WorldClockCity, locale: Locale): String {
    val country = city.countryName(locale)
    return if (city.region.isEmpty()) country
    else stringResource(R.string.world_clock_region_country, city.region, country)
}
