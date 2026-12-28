package app.legenda.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.legenda.core.data.AppGraph
import app.legenda.core.data.AppSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val graph: AppGraph) : ViewModel() {
    /** Null until the first read. */
    val settings: StateFlow<AppSettings?> = graph.settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), null)

    fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { graph.settings.update(transform) }
    }

    /** Clears progress only. Settings and the cover stay. */
    fun resetProgress() {
        viewModelScope.launch { graph.progress.reset() }
    }

    private companion object {
        const val STOP_MS = 5_000L
    }
}
