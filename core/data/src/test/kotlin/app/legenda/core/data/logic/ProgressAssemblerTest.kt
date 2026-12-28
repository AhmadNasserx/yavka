package app.legenda.core.data.logic

import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.Stage
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.model.UnitSummary
import app.legenda.core.engine.progress.DailyOrders
import app.legenda.core.engine.progress.OrderType
import app.legenda.core.engine.progress.Ranks
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.progress.StreakState
import app.legenda.core.engine.session.SessionKind
import app.legenda.core.engine.srs.MemoryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressAssemblerTest {

    private val today = 20_000L
    private val now = 1_000_000_000L

    private val index = CourseIndex(
        stages = listOf(
            Stage(1, "Stage 1", "Этап 1", "A1", "1", listOf(UnitSummary("s1u01", 1, 1, "t", "т", "g"))),
        ),
        words = emptyList(),
    )

    private fun memory(due: Long, stability: Double = 1.0, lapses: Int = 0) =
        MemoryState(stability = stability, difficulty = 5.0, reps = 1, lapses = lapses, lastReview = 0L, due = due)

    private fun stored(
        cards: Map<String, MemoryState> = emptyMap(),
        days: Map<Long, DayTotals> = emptyMap(),
        stepsDone: Map<String, Set<UnitStep>> = emptyMap(),
    ) = StoredProgress(
        cards = cards,
        days = days,
        stepsDone = stepsDone,
        todayOrders = emptyMap(),
        totals = Totals(xp = 0, streak = StreakState(0, 0, null, 0, emptySet()), unlockedStage = 1),
        games = emptyMap(),
        cipherDone = emptySet(),
    )

    @Test
    fun emptyProgressStartsAtRecruitWithFirstLesson() {
        val state = ProgressAssembler.assemble(now, today, index, stored(), speaking = false)
        assertEquals(Ranks.of(0), state.rank)
        assertEquals("s1u01", state.currentUnitId)
        assertEquals(UnitStep.LESSON_1, state.nextStep)
        assertEquals(7, state.week.size)
        assertEquals(0, state.dueCount)
        assertEquals(false, state.activeToday)
    }

    @Test
    fun dueCountCountsCardsAtOrBeforeNow() {
        val cards = mapOf(
            "s1u01w01" to memory(due = now - 1),
            "s1u01w02" to memory(due = now),
            "s1u01w03" to memory(due = now + 1),
        )
        val state = ProgressAssembler.assemble(now, today, index, stored(cards = cards), speaking = false)
        assertEquals(2, state.dueCount)
        assertEquals(3, state.learnedCount)
    }

    @Test
    fun weekHoldsTheLastSevenDaysOldestFirst() {
        val days = mapOf(
            today to DayTotals(xp = 30, minutesMs = 0L),
            today - 6 to DayTotals(xp = 5, minutesMs = 0L),
        )
        val week = ProgressAssembler.assemble(now, today, index, stored(days = days), speaking = false).week
        assertEquals(listOf(5, 0, 0, 0, 0, 0, 30), week)
    }

    private fun finishedLesson() = SessionResult(
        kind = SessionKind.LESSON,
        source = "lesson",
        unitId = "s1u01",
        step = UnitStep.LESSON_1,
        correct = 8,
        total = 10,
        fastAnswers = 0,
        bestCombo = 3,
        spoken = 0,
        listened = 0,
        durationMs = 120_000L,
    )

    @Test
    fun hasReviewsNeedsAnEarlierDayAndCards() {
        val card = mapOf("s1u01w01" to memory(due = now))
        assertFalse(stored().hasReviews(today))
        assertFalse(stored(cards = card, days = mapOf(today to DayTotals(10, 0L))).hasReviews(today))
        assertFalse(stored(days = mapOf(today - 1 to DayTotals(10, 0L))).hasReviews(today))
        assertTrue(stored(cards = card, days = mapOf(today - 1 to DayTotals(10, 0L))).hasReviews(today))
    }

    @Test
    fun ordersHoldStillThroughTheFirstLessonOfDayOne() {
        val before = ProgressAssembler.assemble(now, today, index, stored(), speaking = true).orders.map { it.type }
        val afterLesson = stored(
            cards = mapOf("s1u01w01" to memory(due = now + 1)),
            days = mapOf(today to DayTotals(xp = 25, minutesMs = 0L)),
        )
        val after = ProgressAssembler.assemble(now, today, index, afterLesson, speaking = true).orders.map { it.type }
        assertEquals(before, after)
        assertFalse(OrderType.REVIEW_WORDS in before)

        val planned = FinishPlanner.plan(
            FinishInput(
                result = finishedLesson(),
                today = today,
                index = index,
                stored = stored(),
                dailyGoalXp = 40,
                speaking = true,
                hasReviews = stored().hasReviews(today),
            ),
        ).orderProgress.keys.toList()
        assertEquals(before, planned)
    }

    @Test
    fun reviewOrdersAppearOnTheDayAfterTheFirstPracticedDay() {
        val day = (today until today + 60).first { candidate ->
            DailyOrders.forDay(candidate, hasReviews = true, speaking = true).any { it.type == OrderType.REVIEW_WORDS }
        }
        val cards = mapOf("s1u01w01" to memory(due = now + 1))
        val state = ProgressAssembler.assemble(
            now,
            day,
            index,
            stored(cards = cards, days = mapOf(day - 1 to DayTotals(xp = 25, minutesMs = 0L))),
            speaking = true,
        )
        assertEquals(DailyOrders.forDay(day, hasReviews = true, speaking = true).map { it.type }, state.orders.map { it.type })
        assertTrue(OrderType.REVIEW_WORDS in state.orders.map { it.type })
    }
}
