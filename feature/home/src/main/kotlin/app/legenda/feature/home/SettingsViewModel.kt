package app.legenda.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.legenda.core.data.AppGraph
import app.legenda.core.data.AppSettings
import app.legenda.core.data.localDate
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val graph: AppGraph) : ViewModel() {
    /** Null until the first read. */
    val settings: StateFlow<AppSettings?> = graph.settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), null)

    private var youSave: Job? = null

    fun today(): LocalDate = graph.days.localDate()

    fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { graph.settings.update(transform) }
    }

    /**
     * Saves the name and birthday after a short pause in typing. The write runs on the app scope, so
     * a change made just before leaving the screen still lands.
     */
    fun saveYou(name: String, birthday: LocalDate?) {
        youSave?.cancel()
        youSave = graph.appScope.launch {
            delay(YOU_PAUSE_MS)
            graph.settings.update { it.copy(realName = name, birthday = birthday) }
        }
    }

    /** Clears progress only. Settings and the cover stay. */
    fun resetProgress() {
        viewModelScope.launch { graph.progress.reset() }
    }

    private companion object {
        const val STOP_MS = 5_000L
        const val YOU_PAUSE_MS = 600L
    }
}
