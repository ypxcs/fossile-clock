package io.github.fossile.clock.ui.alarm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.fossile.clock.alarm.AlarmScheduler
import io.github.fossile.clock.data.AlarmRepository
import io.github.fossile.clock.data.prefs.SettingsRepository
import io.github.fossile.clock.di.AppContainer
import io.github.fossile.clock.model.Alarm
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AlarmListViewModel(
    private val repository: AlarmRepository,
    private val scheduler: AlarmScheduler,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    val alarms: StateFlow<List<Alarm>> = repository.observeAlarms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val use24HourFormat: StateFlow<Boolean?> = settingsRepository.use24HourFormat
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun setEnabled(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            repository.setEnabled(id, enabled)
            if (enabled) {
                repository.getAlarm(id)?.let(scheduler::schedule)
            } else {
                scheduler.cancel(id)
            }
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            repository.delete(id)
            scheduler.cancel(id)
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AlarmListViewModel(
                    container.alarmRepository,
                    container.alarmScheduler,
                    container.settingsRepository,
                )
            }
        }
    }
}
