package app.legenda.feature.session

import app.legenda.core.data.AppGraph
import app.legenda.core.data.CardInfo
import app.legenda.core.engine.model.Sentence
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.model.Word
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.session.Exercise
import app.legenda.core.engine.session.SessionBuilder
import app.legenda.core.engine.session.SessionKind
import app.legenda.core.engine.srs.MemoryState
import kotlinx.coroutines.flow.first

/** The items of one session and the facts [SessionResult] needs about it. */
internal class SessionPlan(
    val kind: SessionKind,
    val source: String,
    val unitId: String?,
    val step: UnitStep?,
    val items: List<Exercise>,
    val emptyMessage: String? = null,
    val nextStage: Int? = null,
)

/** Builds the items of a route from the course and the learner's progress. */
internal class SessionLoader(private val graph: AppGraph) {
    private val builder = SessionBuilder()

    suspend fun load(route: Route.Session, speaking: Boolean): SessionPlan = when (route.kind) {
        SessionKind.LESSON -> lesson(route, speaking)
        SessionKind.DRILL -> drill(route)
        SessionKind.REVIEW -> review(route, speaking)
        SessionKind.QUICK -> quick(route, speaking)
        SessionKind.LISTENING -> listening()
        SessionKind.EXAM -> exam(route)
    }

    private suspend fun lesson(route: Route.Session, speaking: Boolean): SessionPlan {
        val unit = graph.course.unit(requireUnit(route))
        val part = when (route.step) {
            UnitStep.LESSON_2 -> 1
            UnitStep.LESSON_3 -> 2
            else -> 0
        }
        return SessionPlan(
            kind = SessionKind.LESSON,
            source = "lesson",
            unitId = unit.id,
            step = route.step,
            items = builder.lesson(unit, part, speaking),
        )
    }

    private suspend fun drill(route: Route.Session): SessionPlan {
        val unit = graph.course.unit(requireUnit(route))
        return SessionPlan(
            kind = SessionKind.DRILL,
            source = "drill",
            unitId = unit.id,
            step = route.step,
            items = builder.drill(unit),
        )
    }

    private suspend fun review(route: Route.Session, speaking: Boolean): SessionPlan {
        val due = graph.progress.due(REVIEW_WORDS)
        val cards = due.ifEmpty { graph.progress.weakest(REVIEW_WORDS) }
        if (cards.isEmpty()) return empty(route, "Nothing to review yet. Learn a few words first.")
        val items = reviewItems(cards, speaking, REVIEW_ITEMS)
        return SessionPlan(SessionKind.REVIEW, "review", null, null, items)
    }

    private suspend fun quick(route: Route.Session, speaking: Boolean): SessionPlan {
        val cards = graph.progress.weakest(QUICK_WORDS)
        if (cards.isEmpty()) return empty(route, "Nothing to drill yet. Learn a few words first.")
        return SessionPlan(SessionKind.QUICK, "quick", null, null, reviewItems(cards, speaking, QUICK_ITEMS))
    }

    private suspend fun listening(): SessionPlan {
        val learned = graph.progress.learned()
        if (learned.isEmpty()) {
            return SessionPlan(
                SessionKind.LISTENING, "listening", null, null, emptyList(),
                "Nothing to listen to yet. Learn a few words first.",
            )
        }
        val state = graph.progress.state.first()
        val index = graph.course.index()
        val pool = SessionPool.poolWords(index, SessionPool.unlockedUnitIds(index, state.unlockedStage, state.stepsDone))
        val sentences = sentencesOf(SessionPool.finishedUnitIds(state.stepsDone))
        val items = builder.listening(learned.map { it.word }.distinctBy { it.id }, sentences, pool, LISTEN_ITEMS)
        return SessionPlan(SessionKind.LISTENING, "listening", null, null, items)
    }

    private suspend fun exam(route: Route.Session): SessionPlan {
        val stageNumber = route.stage ?: 1
        val index = graph.course.index()
        val stage = index.stages.firstOrNull { it.number == stageNumber }
            ?: return empty(route, "This stage has no exam yet.")
        val units = stage.units.map { graph.course.unit(it.id) }
        val last = index.stages.maxOf { it.number }
        return SessionPlan(
            kind = SessionKind.EXAM,
            source = "exam:$stageNumber",
            unitId = null,
            step = null,
            items = builder.exam(units),
            nextStage = (stageNumber + 1).takeIf { it <= last },
        )
    }

    private suspend fun reviewItems(cards: List<CardInfo>, speaking: Boolean, limit: Int): List<Exercise> {
        val words: List<Word> = cards.map { it.word }.distinctBy { it.id }
        val states: Map<String, MemoryState> = cards.associate { it.word.id to it.state }
        val index = graph.course.index()
        val state = graph.progress.state.first()
        val pool = SessionPool.poolWords(index, SessionPool.unlockedUnitIds(index, state.unlockedStage, state.stepsDone))
        val sentences = sentencesOf(words.map { it.unitId }.distinct())
        return builder.review(words, sentences, pool, { states[it] }, speaking, limit)
    }

    private suspend fun sentencesOf(unitIds: List<String>): List<Sentence> =
        unitIds.flatMap { graph.course.unit(it).sentences }

    private fun requireUnit(route: Route.Session): String =
        requireNotNull(route.unitId) { "This session needs a unit." }

    private fun empty(route: Route.Session, message: String) =
        SessionPlan(route.kind, route.kind.name.lowercase(), null, null, emptyList(), message)

    private companion object {
        const val REVIEW_WORDS = 20
        const val REVIEW_ITEMS = 20
        const val QUICK_WORDS = 8
        const val QUICK_ITEMS = 12
        const val LISTEN_ITEMS = 12
    }
}
