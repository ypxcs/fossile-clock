package io.github.fossile.clock.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val SETTINGS_FILE = "settings"

/** Process-wide DataStore instance; the delegate guarantees a single file handle. */
val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = SETTINGS_FILE)

/**
 * User preferences that are not alarm-specific.
 *
 * Only the 12/24-hour preference exists so far; further settings are added as the
 * features that consume them land.
 */
class SettingsRepository(private val dataStore: DataStore<Preferences>) {

    /** `null` means "follow the system setting". */
    val use24HourFormat: Flow<Boolean?> = dataStore.data.map { it[USE_24_HOUR_FORMAT] }

    suspend fun setUse24HourFormat(enabled: Boolean) {
        dataStore.edit { it[USE_24_HOUR_FORMAT] = enabled }
    }

    suspend fun clearUse24HourFormat() {
        dataStore.edit { it.remove(USE_24_HOUR_FORMAT) }
    }

    private companion object {
        val USE_24_HOUR_FORMAT = booleanPreferencesKey("use_24_hour_format")
    }
}
