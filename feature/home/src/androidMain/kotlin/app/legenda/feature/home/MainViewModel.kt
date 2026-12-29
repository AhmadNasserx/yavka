package app.legenda.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.legenda.core.data.AppGraph
import app.legenda.core.data.AppSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class MainViewModel(graph: AppGraph) : ViewModel() {
    /** Null until the first read. The app shows nothing that depends on settings before then. */
    val settings: StateFlow<AppSettings?> = graph.settings.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
