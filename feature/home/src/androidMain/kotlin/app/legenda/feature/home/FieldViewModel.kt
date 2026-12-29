package app.legenda.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.legenda.core.data.AppGraph
import app.legenda.core.data.ProgressState
import app.legenda.feature.home.logic.FieldFacts
import app.legenda.feature.home.logic.FieldPlan
import app.legenda.feature.home.logic.FieldRecommendation
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class FieldContent(
    val facts: FieldFacts,
    val recommendation: FieldRecommendation,
    val stationBest: Int,
    val trayBest: Int,
)

class FieldViewModel(private val graph: AppGraph) : ViewModel() {
    private val index = ReferenceLoader(viewModelScope) { graph.course.index() }

    val content: StateFlow<Load<FieldContent>> = combine(index.state, graph.progress.state) { ref, progress ->
        when (ref) {
            Load.Loading -> Load.Loading
            is Load.Failed -> Load.Failed(ref.message)
            is Load.Ready -> Load.Ready(build(ref.value, progress))
        }
    }
        .catch { emit(Load.Failed(readableError(it))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), Load.Loading)

    fun retry() = index.retry()

    private fun build(index: app.legenda.core.engine.model.CourseIndex, progress: ProgressState): FieldContent {
        val drill = FieldPlan.latestDrillUnit(index, progress.stepsDone)
        val facts = FieldFacts(
            cipherDone = progress.cipherDone.size,
            learned = progress.learnedCount,
            dueCount = progress.dueCount,
            stationBest = progress.stationBest,
            drillUnitId = drill?.first,
            drillUnitTitle = drill?.second,
        )
        return FieldContent(
            facts = facts,
            recommendation = FieldPlan.recommend(facts),
            stationBest = progress.stationBest,
            trayBest = progress.trayBest,
        )
    }

    private companion object {
        const val STOP_MS = 5_000L
    }
}
