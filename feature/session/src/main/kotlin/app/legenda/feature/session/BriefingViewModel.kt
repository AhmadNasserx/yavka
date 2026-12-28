package app.legenda.feature.session

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.legenda.core.audio.Audio
import app.legenda.core.data.AppGraph
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Loads one unit for its briefing and follows the finished steps, so the button stays current. */
class BriefingViewModel(
    private val unitId: String,
    private val graph: AppGraph,
    private val audio: Audio,
) : ViewModel() {

    private val _ui = MutableStateFlow(BriefingUi())
    val ui: StateFlow<BriefingUi> = _ui.asStateFlow()

    init {
        load()
        viewModelScope.launch {
            graph.progress.state.collect { progress ->
                _ui.update { it.copy(done = progress.stepsDone[unitId].orEmpty()) }
            }
        }
    }

    fun load() {
        _ui.update { it.copy(loading = true, message = null) }
        viewModelScope.launch {
            try {
                val unit = graph.course.unit(unitId)
                _ui.update { it.copy(loading = false, unit = unit) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update { it.copy(loading = false, message = "This briefing did not open. Try again.") }
            }
        }
    }

    fun play(text: String, slow: Boolean = false) {
        viewModelScope.launch { audio.speak(text, rate = if (slow) SLOW_RATE else 1f) }
    }

    override fun onCleared() {
        audio.stop()
    }

    companion object {
        private const val SLOW_RATE = 0.7f

        fun factory(unitId: String, application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                BriefingViewModel(unitId, AppGraph.get(application), Audio.get(application))
            }
        }
    }
}
