package app.legenda.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.legenda.core.data.AppGraph
import app.legenda.core.data.CardInfo
import app.legenda.core.data.ProgressState
import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.Sentence
import app.legenda.core.engine.model.Survival
import app.legenda.core.engine.model.Word
import app.legenda.core.engine.text.Ru
import app.legenda.feature.home.logic.UnitRules
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** A unit whose briefing is open to read. */
data class BriefingItem(val unitId: String, val stage: Int, val unitTitle: String, val briefingTitle: String)

class ArchiveViewModel(private val graph: AppGraph) : ViewModel() {
    private val index = ReferenceLoader(viewModelScope) { graph.course.index() }
    private val lifelines = ReferenceLoader(viewModelScope) { graph.course.survival().phrases }

    /** Every learned word. Reloads whenever progress changes. */
    val words: StateFlow<Load<List<CardInfo>>> = graph.progress.state
        .map<ProgressState, Load<List<CardInfo>>> { Load.Ready(graph.progress.learned()) }
        .catch { emit(Load.Failed(readableError(it))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), Load.Loading)

    val briefings: StateFlow<Load<List<BriefingItem>>> = combine(index.state, graph.progress.state) { ref, progress ->
        when (ref) {
            Load.Loading -> Load.Loading
            is Load.Failed -> Load.Failed(ref.message)
            is Load.Ready -> Load.Ready(openBriefings(ref.value, progress))
        }
    }
        .catch { emit(Load.Failed(readableError(it))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), Load.Loading)

    val survival: StateFlow<Load<List<Survival>>> = lifelines.state

    fun retry() {
        index.retry()
        lifelines.retry()
    }

    fun nowMillis(): Long = graph.clock.nowMillis()

    fun epochDay(): Long = graph.days.today()

    /** Sentences from the word's own unit that contain it, at most three. */
    suspend fun examples(word: Word): List<Sentence> {
        val needle = Ru.normalize(word.ru)
        return graph.course.unit(word.unitId).sentences
            .filter { Ru.normalize(it.ru).contains(needle) }
            .take(EXAMPLE_COUNT)
    }

    private suspend fun openBriefings(index: CourseIndex, progress: ProgressState): List<BriefingItem> {
        val open = UnitRules.unlockedIds(index, progress.unlockedStage, progress.stepsDone)
        return index.stages.sortedBy { it.number }.flatMap { stage ->
            stage.units.sortedBy { it.order }.filter { it.id in open }.map { unit ->
                BriefingItem(
                    unitId = unit.id,
                    stage = stage.number,
                    unitTitle = unit.title,
                    briefingTitle = graph.course.unit(unit.id).briefing.title,
                )
            }
        }
    }

    private companion object {
        const val STOP_MS = 5_000L
        const val EXAMPLE_COUNT = 3
    }
}
