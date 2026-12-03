package io.github.fossile.clock.ui.stopwatch

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.fossile.clock.data.prefs.StopwatchRepository
import io.github.fossile.clock.di.AppContainer
import io.github.fossile.clock.model.StopwatchAction
import io.github.fossile.clock.model.StopwatchSession
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal sealed interface StopwatchUiState {
    data object Loading : StopwatchUiState
    data object LoadFailed : StopwatchUiState
    data class Ready(val session: StopwatchSession?) : StopwatchUiState
}

internal class StopwatchViewModel(private val repository: StopwatchRepository) : ViewModel() {

    private val state = MutableStateFlow<StopwatchUiState>(StopwatchUiState.Loading)
    val uiState = state.asStateFlow()

    private val writeFailed = MutableStateFlow(false)
    val hasWriteError = writeFailed.asStateFlow()

    init {
        observeSession()
    }

    fun retryLoad() {
        if (state.value == StopwatchUiState.LoadFailed) observeSession()
    }

    private fun observeSession() {
        state.value = StopwatchUiState.Loading
        viewModelScope.launch {
            try {
                repository.session.collect { state.value = StopwatchUiState.Ready(it) }
            } catch (_: IOException) {
                state.value = StopwatchUiState.LoadFailed
            }
        }
    }

    fun onAction(action: StopwatchAction) {
        if (state.value !is StopwatchUiState.Ready) return
        val nowMillis = SystemClock.elapsedRealtime()
        viewModelScope.launch {
            try {
                repository.applyAction(action, nowMillis)
                writeFailed.value = false
            } catch (_: IOException) {
                writeFailed.value = true
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { StopwatchViewModel(container.stopwatchRepository) }
        }
    }
}
