package app.legenda.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.legenda.core.data.AppGraph
import app.legenda.core.data.ProgressState
import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.Stage
import app.legenda.core.engine.model.UnitSummary
import app.legenda.feature.home.logic.UnitRules
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class AlbumUnit(val unit: UnitSummary, val earned: Boolean, val lockedReason: String?)

data class AlbumStage(val stage: Stage, val units: List<AlbumUnit>)

class AlbumViewModel(private val graph: AppGraph) : ViewModel() {
    private val index = ReferenceLoader(viewModelScope) { graph.course.index() }

    val stages: StateFlow<Load<List<AlbumStage>>> = combine(index.state, graph.progress.state) { ref, progress ->
        when (ref) {
            Load.Loading -> Load.Loading
            is Load.Failed -> Load.Failed(ref.message)
            is Load.Ready -> Load.Ready(build(ref.value, progress))
        }
    }
        .catch { emit(Load.Failed(readableError(it))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), Load.Loading)

    fun retry() = index.retry()

    private fun build(course: CourseIndex, progress: ProgressState): List<AlbumStage> =
        course.stages.sortedBy { it.number }.map { stage ->
            AlbumStage(
                stage = stage,
                units = stage.units.sortedBy { it.order }.map { unit ->
                    AlbumUnit(
                        unit = unit,
                        earned = UnitRules.isFinished(progress.stepsDone[unit.id]),
                        lockedReason = UnitRules.lockedReason(unit.id, course, progress.unlockedStage, progress.stepsDone),
                    )
                },
            )
        }

    private companion object {
        const val STOP_MS = 5_000L
    }
}
