package io.github.fossile.clock.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private const val SETTINGS_FILE = "settings"
private const val DEFAULT_DYNAMIC_COLOR = false

/** Process-wide DataStore instance; the delegate guarantees a single file handle. */
val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = SETTINGS_FILE)

enum class ThemeMode { System, Light, Dark }

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.System,
    val dynamicColor: Boolean = DEFAULT_DYNAMIC_COLOR,
    val use24HourFormat: Boolean? = null,
)

/** User preferences that are not alarm-specific. */
class SettingsRepository(private val dataStore: DataStore<Preferences>) {

    val preferences: Flow<AppPreferences> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { stored ->
            AppPreferences(
                themeMode = ThemeMode.entries.firstOrNull { it.name == stored[THEME_MODE] } ?: ThemeMode.System,
                dynamicColor = stored[DYNAMIC_COLOR] ?: DEFAULT_DYNAMIC_COLOR,
                use24HourFormat = stored[USE_24_HOUR_FORMAT],
            )
        }
        .distinctUntilChanged()

    /** `null` clears the override and follows the system setting. */
    suspend fun setUse24HourFormat(enabled: Boolean?) {
        dataStore.edit {
            if (enabled == null) it.remove(USE_24_HOUR_FORMAT)
            else it[USE_24_HOUR_FORMAT] = enabled
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[DYNAMIC_COLOR] = enabled }
    }

    private companion object {
        val USE_24_HOUR_FORMAT = booleanPreferencesKey("use_24_hour_format")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
    }
}
