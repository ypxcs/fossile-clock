package io.github.fossile.clock.ui.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.fossile.clock.di.AppContainer
import io.github.fossile.clock.model.TimerState
import io.github.fossile.clock.timer.TimerController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TimerUiState(
    val timer: TimerState = TimerState.Idle,
    val hours: String = "",
    val minutes: String = "",
    val seconds: String = "",
) {
    val durationMillis: Long get() = parseTimerDuration(hours, minutes, seconds)

    val canStart: Boolean get() = durationMillis > 0L
}

/**
 * Backs the timer tab. The ticking countdown is deliberately not modelled here: the
 * screen derives the remaining time from [TimerState.Running.endAtMillis] on each
 * frame, so nothing has to be kept in sync when the process is recreated.
 */
class TimerViewModel(private val controller: TimerController) : ViewModel() {

    private val inputs = MutableStateFlow(TimerInputs())

    val uiState: StateFlow<TimerUiState> = combine(controller.state, inputs) { timer, input ->
        TimerUiState(
            timer = timer,
            hours = input.hours,
            minutes = input.minutes,
            seconds = input.seconds,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), TimerUiState())

    fun setHours(raw: String) = inputs.update { it.copy(hours = sanitizeTimerUnit(raw)) }

    fun setMinutes(raw: String) = inputs.update { it.copy(minutes = sanitizeTimerUnit(raw)) }

    fun setSeconds(raw: String) = inputs.update { it.copy(seconds = sanitizeTimerUnit(raw)) }

    fun applyPreset(minutes: Long) =
        inputs.update { it.copy(hours = "", minutes = minutes.toString(), seconds = "") }

    fun start() = viewModelScope.launch { controller.start(inputs.value.durationMillis) }

    fun pause() = viewModelScope.launch { controller.pause() }

    fun resume() = viewModelScope.launch { controller.resume() }

    fun cancel() = viewModelScope.launch { controller.cancel() }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { TimerViewModel(container.timerController) }
        }
    }
}
