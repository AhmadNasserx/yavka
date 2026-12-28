package app.legenda.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.legenda.core.data.AppGraph
import app.legenda.core.data.AppSettings
import app.legenda.core.data.ProgressState
import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.progress.DailyOrder
import app.legenda.feature.home.logic.DayPart
import app.legenda.feature.home.logic.Format
import app.legenda.feature.home.logic.LineItem
import app.legenda.feature.home.logic.RouteLine
import app.legenda.feature.home.logic.RouteLineBuilder
import app.legenda.feature.home.logic.RouteVoice
import app.legenda.feature.home.logic.VoiceState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class RouteReference(val index: CourseIndex, val cipherGroups: List<String>)

data class RouteHeader(
    val streak: Int,
    val lit: Boolean,
    val xpToday: Int,
    val goalXp: Int,
    val rankTitle: String,
    val rankTitleRu: String,
    val rankFraction: Float,
    val nextRankTitle: String?,
    val xpToNext: Int?,
    val voice: RouteVoice,
)

data class RouteContent(
    val header: RouteHeader,
    val orders: List<DailyOrder>,
    val fading: Int,
    val line: RouteLine,
    val cipherDone: Set<String>,
    val cipherGroups: List<String>,
    val stepsDone: Map<String, Set<UnitStep>>,
    val index: CourseIndex,
    val unlockedStage: Int,
    /** The stage of the current station, which colours the header poster. */
    val accentStage: Int,
)

class RouteViewModel(private val graph: AppGraph) : ViewModel() {
    private val reference = ReferenceLoader(viewModelScope) {
        RouteReference(
            index = graph.course.index(),
            cipherGroups = graph.course.alphabet().groups.map { it.id },
        )
    }

    /** Set when the learner chooses "Not now" on the cipher. Kept for this visit only. */
    private val cipherSkipped = MutableStateFlow(false)

    val content: StateFlow<Load<RouteContent>> = combine(
        reference.state,
        graph.progress.state,
        graph.settings.settings,
        cipherSkipped,
    ) { ref, progress, settings, skipped ->
        when (ref) {
            Load.Loading -> Load.Loading
            is Load.Failed -> Load.Failed(ref.message)
            is Load.Ready -> Load.Ready(build(ref.value, progress, settings, skipped))
        }
    }
        .catch { emit(Load.Failed(readableError(it))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), Load.Loading)

    fun retry() = reference.retry()

    fun skipCipher() {
        cipherSkipped.value = true
    }

    private fun build(
        ref: RouteReference,
        progress: ProgressState,
        settings: AppSettings,
        skipped: Boolean,
    ): RouteContent {
        val line = RouteLineBuilder.build(
            index = ref.index,
            unlockedStage = progress.unlockedStage,
            stepsDone = progress.stepsDone,
            cipherDone = progress.cipherDone,
            cipherTotal = ref.cipherGroups.size,
            cipherSkipped = skipped,
        )
        val rank = progress.rank
        val next = progress.nextRank
        val voice = RouteVoice.of(
            VoiceState(
                part = DayPart.at(graph.clock.nowMillis()),
                activeToday = progress.activeToday,
                streak = progress.streak.count,
                epochDay = graph.days.today(),
            ),
        )
        return RouteContent(
            header = RouteHeader(
                streak = progress.streak.count,
                lit = progress.activeToday,
                xpToday = progress.todayXp,
                goalXp = settings.dailyGoalXp,
                rankTitle = rank.title,
                rankTitleRu = rank.titleRu,
                rankFraction = Format.rankFraction(progress.xp, rank, next),
                nextRankTitle = next?.title,
                xpToNext = next?.let { it.minXp - progress.xp },
                voice = voice,
            ),
            orders = progress.orders,
            fading = progress.dueCount,
            line = line,
            cipherDone = progress.cipherDone,
            cipherGroups = ref.cipherGroups,
            stepsDone = progress.stepsDone,
            index = ref.index,
            unlockedStage = progress.unlockedStage,
            accentStage = when (val item = line.items.firstOrNull { it.key == line.currentKey }) {
                is LineItem.UnitStation -> item.stageNumber
                is LineItem.ExamStation -> item.stage
                is LineItem.StageHeader -> item.stage.number
                else -> 1
            },
        )
    }

    private companion object {
        const val STOP_MS = 5_000L
    }
}
