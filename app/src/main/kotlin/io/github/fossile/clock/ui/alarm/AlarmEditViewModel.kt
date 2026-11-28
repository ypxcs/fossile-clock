package io.github.fossile.clock.ui.alarm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.fossile.clock.alarm.AlarmScheduler
import io.github.fossile.clock.data.AlarmRepository
import io.github.fossile.clock.di.AppContainer
import io.github.fossile.clock.model.Alarm
import io.github.fossile.clock.model.DaysOfWeek
import java.time.DayOfWeek
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AlarmEditUiState(
    val hour: Int = DEFAULT_HOUR,
    val minute: Int = 0,
    val days: DaysOfWeek = DaysOfWeek(DaysOfWeek.NONE),
    val label: String = "",
    val enabled: Boolean = true,
    val isNew: Boolean = true,
    val isLoaded: Boolean = true,
) {
    private companion object {
        const val DEFAULT_HOUR = 7
    }
}

/**
 * Backs the add/edit alarm screen. [alarmId] of [Alarm.NO_ID] means "new alarm".
 *
 * Fields that the UI does not edit yet (vibrate, ringtone, snooze) are carried
 * over from the stored alarm so saving never silently resets them.
 */
class AlarmEditViewModel(
    private val repository: AlarmRepository,
    private val scheduler: AlarmScheduler,
    private val alarmId: Long,
) : ViewModel() {

    private var original: Alarm? = null

    private val _uiState = MutableStateFlow(AlarmEditUiState(isNew = alarmId == Alarm.NO_ID, isLoaded = alarmId == Alarm.NO_ID))
    val uiState: StateFlow<AlarmEditUiState> = _uiState.asStateFlow()

    init {
        if (alarmId != Alarm.NO_ID) {
            viewModelScope.launch {
                val stored = repository.getAlarm(alarmId)
                original = stored
                _uiState.update { current ->
                    if (stored == null) {
                        current.copy(isLoaded = true)
                    } else {
                        current.copy(
                            hour = stored.hour,
                            minute = stored.minute,
                            days = stored.days,
                            label = stored.label,
                            enabled = stored.enabled,
                            isNew = false,
                            isLoaded = true,
                        )
                    }
                }
            }
        }
    }

    fun setHour(hour: Int) = _uiState.update { it.copy(hour = hour) }

    fun setMinute(minute: Int) = _uiState.update { it.copy(minute = minute) }

    fun toggleDay(day: DayOfWeek) = _uiState.update { it.copy(days = it.days.toggle(day)) }

    fun setLabel(label: String) = _uiState.update { it.copy(label = label) }

    fun setEnabled(enabled: Boolean) = _uiState.update { it.copy(enabled = enabled) }

    fun save(onSaved: () -> Unit) {
        val state = _uiState.value
        val base = original
        val alarm = Alarm(
            id = alarmId,
            hour = state.hour,
            minute = state.minute,
            days = state.days,
            label = state.label.trim(),
            enabled = state.enabled,
            vibrate = base?.vibrate ?: true,
            ringtoneUri = base?.ringtoneUri,
            snoozeMinutes = base?.snoozeMinutes ?: Alarm.DEFAULT_SNOOZE_MINUTES,
        )
        viewModelScope.launch {
            val savedId = repository.save(alarm)
            val saved = alarm.copy(id = savedId)
            if (saved.enabled) scheduler.schedule(saved) else scheduler.cancel(savedId)
            onSaved()
        }
    }

    fun delete(onDeleted: () -> Unit) {
        if (alarmId == Alarm.NO_ID) {
            onDeleted()
            return
        }
        viewModelScope.launch {
            repository.delete(alarmId)
            scheduler.cancel(alarmId)
            onDeleted()
        }
    }

    companion object {
        fun factory(container: AppContainer, alarmId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AlarmEditViewModel(container.alarmRepository, container.alarmScheduler, alarmId)
            }
        }
    }
}
