package io.github.fossile.clock.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.fossile.clock.model.TimerState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Persists the single countdown timer.
 *
 * It shares [Context.settingsDataStore] with [SettingsRepository] but keeps its own
 * keys, so no second DataStore instance is needed and no Room schema changes either.
 * A [TimerState.Paused] value stores the remaining time while a [TimerState.Running]
 * one stores the absolute end instant; the status key says which of the two the rest
 * of the fields belong to, so a leftover value from the previous state is ignored
 * rather than having to be cleared.
 */
class TimerRepository(private val dataStore: DataStore<Preferences>) {

    val state: Flow<TimerState> = dataStore.data.map { it.toTimerState() }

    suspend fun save(state: TimerState) {
        dataStore.edit { preferences ->
            when (state) {
                TimerState.Idle -> preferences[KEY_STATUS] = STATUS_IDLE

                is TimerState.Running -> {
                    preferences[KEY_STATUS] = STATUS_RUNNING
                    preferences[KEY_DURATION] = state.durationMillis
                    preferences[KEY_END_AT] = state.endAtMillis
                }

                is TimerState.Paused -> {
                    preferences[KEY_STATUS] = STATUS_PAUSED
                    preferences[KEY_DURATION] = state.durationMillis
                    preferences[KEY_REMAINING] = state.remainingMillis
                }
            }
        }
    }

    private fun Preferences.toTimerState(): TimerState {
        val duration = this[KEY_DURATION] ?: return TimerState.Idle
        return when (this[KEY_STATUS]) {
            STATUS_RUNNING -> TimerState.Running(
                endAtMillis = this[KEY_END_AT] ?: return TimerState.Idle,
                durationMillis = duration,
            )

            STATUS_PAUSED -> TimerState.Paused(
                remainingMillis = this[KEY_REMAINING] ?: duration,
                durationMillis = duration,
            )

            else -> TimerState.Idle
        }
    }

    private companion object {
        const val STATUS_IDLE = "idle"
        const val STATUS_RUNNING = "running"
        const val STATUS_PAUSED = "paused"

        val KEY_STATUS = stringPreferencesKey("timer_status")
        val KEY_END_AT = longPreferencesKey("timer_end_at")
        val KEY_REMAINING = longPreferencesKey("timer_remaining")
        val KEY_DURATION = longPreferencesKey("timer_duration")
    }
}
