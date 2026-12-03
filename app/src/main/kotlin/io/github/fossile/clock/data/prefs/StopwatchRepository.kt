package io.github.fossile.clock.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.fossile.clock.model.StopwatchAction
import io.github.fossile.clock.model.StopwatchSession
import io.github.fossile.clock.model.transition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal class StopwatchRepository(
    private val dataStore: DataStore<Preferences>,
    private val bootCount: Int?,
) {
    // Without a boot identity we can still time a session, but cannot safely restore one.
    private val inMemory = MutableStateFlow<StopwatchSession?>(null)
    val session: Flow<StopwatchSession?> =
        if (bootCount == null) inMemory else dataStore.data.map { it.toSession() }

    suspend fun applyAction(action: StopwatchAction, nowMillis: Long) {
        val currentBoot = bootCount
        if (currentBoot == null) {
            inMemory.update { it.transition(action, nowMillis) }
            return
        }
        dataStore.edit { prefs ->
            val current = prefs.toSession()
            val next = current.transition(action, nowMillis)
            if (next == current) return@edit
            if (next == null) {
                prefs.remove(KEY_BOOT_COUNT)
                prefs.remove(KEY_ACCUMULATED)
                prefs.remove(KEY_STARTED_AT)
                prefs.remove(KEY_SPLITS)
            } else {
                prefs[KEY_BOOT_COUNT] = currentBoot
                prefs[KEY_ACCUMULATED] = next.accumulatedMillis
                val startedAt = next.startedAtMillis
                if (startedAt == null) prefs.remove(KEY_STARTED_AT)
                else prefs[KEY_STARTED_AT] = startedAt
                if (next.splitsMillis.isEmpty()) prefs.remove(KEY_SPLITS)
                else prefs[KEY_SPLITS] = next.splitsMillis.joinToString(",")
            }
        }
    }

    private fun Preferences.toSession(): StopwatchSession? {
        if (this[KEY_BOOT_COUNT] != bootCount) return null
        val accumulated = this[KEY_ACCUMULATED]?.takeIf { it >= 0L } ?: return null
        val startedAt = this[KEY_STARTED_AT]
        if (startedAt != null && startedAt < 0L) return null
        val splits = this[KEY_SPLITS]?.split(',')?.map {
            it.toLongOrNull()?.takeIf { millis -> millis >= 0L } ?: return null
        }.orEmpty()
        if (splits.zipWithNext().any { (previous, next) -> next < previous }) return null
        if (startedAt == null && (splits.lastOrNull() ?: 0L) > accumulated) return null
        return StopwatchSession(accumulated, startedAt, splits)
    }

    private companion object {
        val KEY_BOOT_COUNT = intPreferencesKey("stopwatch_boot_count")
        val KEY_ACCUMULATED = longPreferencesKey("stopwatch_accumulated")
        val KEY_STARTED_AT = longPreferencesKey("stopwatch_started_at")
        val KEY_SPLITS = stringPreferencesKey("stopwatch_splits")
    }
}
