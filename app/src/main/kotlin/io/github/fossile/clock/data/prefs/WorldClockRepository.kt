package io.github.fossile.clock.data.prefs

import android.content.res.AssetManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.fossile.clock.data.WorldClockCity
import io.github.fossile.clock.data.parseWorldClockCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal class WorldClockRepository(
    private val dataStore: DataStore<Preferences>,
    private val assets: AssetManager,
) {
    val savedCityIds: Flow<Set<String>> = dataStore.data
        .map { it[KEY_SAVED_CITIES].orEmpty() }
        .distinctUntilChanged()

    suspend fun loadCatalog(): List<WorldClockCity> = withContext(Dispatchers.IO) {
        assets.open("world_clock_cities.tsv").bufferedReader().useLines { parseWorldClockCatalog(it) }
    }

    suspend fun setSaved(cityId: String, saved: Boolean) {
        dataStore.edit { preferences ->
            val ids = preferences[KEY_SAVED_CITIES].orEmpty()
            preferences[KEY_SAVED_CITIES] = if (saved) ids + cityId else ids - cityId
        }
    }

    private companion object {
        val KEY_SAVED_CITIES = stringSetPreferencesKey("world_clock_saved_cities")
    }
}
