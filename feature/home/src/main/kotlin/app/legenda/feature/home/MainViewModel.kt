package app.legenda.feature.home

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.legenda.core.data.AppGraph
import app.legenda.core.data.AppSettings
import app.legenda.core.data.CardInfo
import app.legenda.core.data.ProgressState
import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.Survival
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Everything the four tabs read: the course map, progress, settings and the learned words. */
data class MainUi(
    val index: Load<CourseIndex> = Load.Loading,
    val progress: ProgressState? = null,
    val settings: AppSettings? = null,
    val learned: List<CardInfo> = emptyList(),
    val survival: List<Survival> = emptyList(),
    val cipherGroups: Int = 0,
    val now: Long = 0L,
)

class MainViewModel(private val graph: AppGraph) : ViewModel() {
    private val mutable = MutableStateFlow(MainUi())
    val ui: StateFlow<MainUi> = mutable.asStateFlow()

    init {
        reload()
        viewModelScope.launch {
            graph.progress.state.collect { progress ->
                mutable.value = mutable.value.copy(progress = progress, now = graph.clock.nowMillis())
                refreshLearned()
            }
        }
        viewModelScope.launch {
            graph.settings.settings.collect { settings -> mutable.value = mutable.value.copy(settings = settings) }
        }
    }

    fun reload() {
        mutable.value = mutable.value.copy(index = Load.Loading)
        viewModelScope.launch {
            mutable.value = try {
                val index = graph.course.index()
                val groups = graph.course.alphabet().groups.size
                val survival = graph.course.survival().phrases
                mutable.value.copy(index = Load.Ready(index), cipherGroups = groups, survival = survival)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                mutable.value.copy(index = Load.Failed(readableError(error)))
            }
        }
    }

    private suspend fun refreshLearned() {
        try {
            mutable.value = mutable.value.copy(learned = graph.progress.learned())
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            Unit
        }
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer { MainViewModel(AppGraph.get(application)) }
        }
    }
}
