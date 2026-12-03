package io.github.fossile.clock.ui.clock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.fossile.clock.data.WorldClockCity
import io.github.fossile.clock.data.prefs.WorldClockRepository
import io.github.fossile.clock.di.AppContainer
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal sealed interface WorldClockUiState {
    data object Loading : WorldClockUiState
    data object LoadFailed : WorldClockUiState
    data class Ready(
        val catalog: List<WorldClockCity>,
        val savedIds: Set<String>,
    ) : WorldClockUiState
}

internal class WorldClockViewModel(private val repository: WorldClockRepository) : ViewModel() {
    private val state = MutableStateFlow<WorldClockUiState>(WorldClockUiState.Loading)
    val uiState = state.asStateFlow()

    private val writeFailed = MutableStateFlow(false)
    val hasWriteError = writeFailed.asStateFlow()

    init {
        load()
    }

    fun retryLoad() {
        if (state.value == WorldClockUiState.LoadFailed) load()
    }

    private fun load() {
        state.value = WorldClockUiState.Loading
        viewModelScope.launch {
            try {
                val catalog = repository.loadCatalog()
                repository.savedCityIds.collect { state.value = WorldClockUiState.Ready(catalog, it) }
            } catch (_: IOException) {
                state.value = WorldClockUiState.LoadFailed
            }
        }
    }

    fun setSaved(city: WorldClockCity, saved: Boolean) {
        viewModelScope.launch {
            try {
                repository.setSaved(city.id, saved)
                writeFailed.value = false
            } catch (_: IOException) {
                writeFailed.value = true
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { WorldClockViewModel(container.worldClockRepository) }
        }
    }
}
