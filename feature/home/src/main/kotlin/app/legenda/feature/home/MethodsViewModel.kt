package app.legenda.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.legenda.core.data.AppGraph
import app.legenda.core.engine.model.MethodCard
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class MethodsViewModel(graph: AppGraph) : ViewModel() {
    private val loader = ReferenceLoader(viewModelScope) { graph.course.methods().cards }

    val state: StateFlow<Load<List<MethodCard>>> = loader.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), Load.Loading)

    fun retry() = loader.retry()

    private companion object {
        const val STOP_MS = 5_000L
    }
}
