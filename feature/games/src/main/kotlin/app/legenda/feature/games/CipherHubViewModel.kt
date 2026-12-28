package app.legenda.feature.games

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.legenda.core.data.AppGraph
import app.legenda.core.engine.model.Alphabet
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

data class HubGroup(
    val id: String,
    val title: String,
    val letters: List<String>,
    val done: Boolean,
    val recommended: Boolean,
)

data class HubContent(val groups: List<HubGroup>, val lettersDone: Int, val lettersTotal: Int)

sealed interface HubState {
    data object Loading : HubState
    data object Failed : HubState
    data class Ready(val content: HubContent) : HubState
}

/** The six groups with their state. The first group not yet done is the one recommended next. */
internal fun hubContent(alphabet: Alphabet, done: Set<String>): HubContent {
    val next = alphabet.groups.firstOrNull { it.id !in done }?.id
    val groups = alphabet.groups.map { group ->
        HubGroup(
            id = group.id,
            title = group.title,
            letters = group.letters.map { it.upper },
            done = group.id in done,
            recommended = group.id == next,
        )
    }
    return HubContent(
        groups = groups,
        lettersDone = alphabet.groups.filter { it.id in done }.sumOf { it.letters.size },
        lettersTotal = alphabet.groups.sumOf { it.letters.size },
    )
}

class CipherHubViewModel(private val graph: AppGraph) : ViewModel() {

    private val _state = MutableStateFlow<HubState>(HubState.Loading)
    val state: StateFlow<HubState> = _state.asStateFlow()

    private var job: Job? = null

    init {
        load()
    }

    fun load() {
        job?.cancel()
        _state.value = HubState.Loading
        job = viewModelScope.launch {
            try {
                val alphabet = graph.course.alphabet()
                graph.progress.state
                    .map { it.cipherDone }
                    .distinctUntilChanged()
                    .collect { done -> _state.value = HubState.Ready(hubContent(alphabet, done)) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.value = HubState.Failed
            }
        }
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer { CipherHubViewModel(AppGraph.get(application)) }
        }
    }
}
