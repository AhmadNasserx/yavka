package app.legenda.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.legenda.core.data.AppGraph
import app.legenda.core.data.AppSettings
import app.legenda.core.data.CardInfo
import app.legenda.core.data.ProgressState
import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.LegendPack
import app.legenda.core.engine.progress.Rank
import app.legenda.feature.home.logic.Format
import app.legenda.feature.home.logic.UnitRules
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class FileContent(
    val progress: ProgressState,
    val goalXp: Int,
    val rank: Rank,
    val nextRank: Rank?,
    val rankFraction: Float,
    val minutes: Int,
    val levelLine: String,
    val hardest: List<CardInfo>,
    val townEn: String?,
    val jobEn: String?,
    val settings: AppSettings,
)

class FileViewModel(private val graph: AppGraph) : ViewModel() {
    private val index = ReferenceLoader(viewModelScope) { graph.course.index() }
    private val legend = ReferenceLoader(viewModelScope) { graph.course.legend() }

    val content: StateFlow<Load<FileContent>> = combine(
        index.state,
        legend.state,
        graph.progress.state,
        graph.settings.settings,
    ) { ref, pack, progress, settings ->
        when {
            ref is Load.Failed -> Load.Failed(ref.message)
            pack is Load.Failed -> Load.Failed(pack.message)
            ref is Load.Ready && pack is Load.Ready -> Load.Ready(build(ref.value, pack.value, progress, settings))
            else -> Load.Loading
        }
    }
        .catch { emit(Load.Failed(readableError(it))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), Load.Loading)

    fun retry() {
        index.retry()
        legend.retry()
    }

    private fun build(course: CourseIndex, pack: LegendPack, progress: ProgressState, settings: AppSettings): FileContent {
        val stage = UnitRules.stageOf(course, progress.currentUnitId) ?: course.stages.maxByOrNull { it.number }
        val rank = progress.rank
        val town = settings.legend?.townRu?.let { ru -> pack.towns.firstOrNull { it.ru == ru } }
        val job = settings.legend?.jobRu?.let { ru -> pack.jobs.firstOrNull { it.ru == ru } }
        return FileContent(
            progress = progress,
            goalXp = settings.dailyGoalXp,
            rank = rank,
            nextRank = progress.nextRank,
            rankFraction = Format.rankFraction(progress.xp, rank, progress.nextRank),
            minutes = progress.minutesTotal,
            levelLine = Format.levelLine(stage?.cefr, stage?.ilr, progress.learnedCount),
            hardest = progress.hardest,
            townEn = town?.en,
            jobEn = job?.en,
            settings = settings,
        )
    }

    private companion object {
        const val STOP_MS = 5_000L
    }
}
