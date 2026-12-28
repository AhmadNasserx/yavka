package app.legenda.core.data.logic

import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.Stage
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.model.UnitSummary
import app.legenda.core.engine.progress.DailyOrders
import app.legenda.core.engine.progress.OrderType
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.progress.StreakState
import app.legenda.core.engine.session.SessionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinishPlannerTest {

    private val today = 20_000L

    private val index = CourseIndex(
        stages = listOf(
            Stage(1, "Stage 1", "Этап 1", "A1", "1", listOf(unit("s1u01", 1, 1))),
            Stage(2, "Stage 2", "Этап 2", "A2", "2", listOf(unit("s2u01", 2, 1))),
        ),
        words = emptyList(),
    )

    private fun unit(id: String, stage: Int, order: Int) = UnitSummary(id, stage, order, id, id, "goal")

    private fun emptyStored(
        stepsDone: Map<String, Set<UnitStep>> = emptyMap(),
        unlockedStage: Int = 1,
        xp: Int = 0,
        todayXp: Int = 0,
        todayOrders: Map<OrderType, OrderProgress> = emptyMap(),
    ) = StoredProgress(
        cards = emptyMap(),
        days = if (todayXp == 0) emptyMap() else mapOf(today to DayTotals(todayXp, 0L)),
        stepsDone = stepsDone,
        todayOrders = todayOrders,
        totals = Totals(xp, StreakState(0, 0, null, 0, emptySet()), unlockedStage),
        games = emptyMap(),
        cipherDone = emptySet(),
    )

    private fun lesson(
        unitId: String = "s1u01",
        step: UnitStep? = UnitStep.LESSON_1,
        correct: Int = 8,
        total: Int = 10,
        kind: SessionKind? = SessionKind.LESSON,
        source: String = "lesson",
    ) = SessionResult(
        kind = kind,
        source = source,
        unitId = unitId,
        step = step,
        correct = correct,
        total = total,
        fastAnswers = 0,
        bestCombo = 3,
        spoken = 0,
        listened = 0,
        durationMs = 120_000L,
    )

    private fun plan(
        result: SessionResult,
        stored: StoredProgress = emptyStored(),
        goal: Int = 40,
    ) = FinishPlanner.plan(
        FinishInput(
            result = result,
            today = today,
            index = index,
            stored = stored,
            dailyGoalXp = goal,
            speaking = false,
            hasReviews = false,
        ),
    )

    @Test
    fun firstCompletionRecordsTheStepAndEarnsXp() {
        val plan = plan(lesson())
        assertEquals("s1u01" to UnitStep.LESSON_1, plan.newStep)
        assertTrue(plan.addedXp > 0)
        assertEquals(plan.addedXp, plan.reward.xp)
        assertEquals(plan.addedXp, plan.xp)
    }

    @Test
    fun repeatedStepRecordsNothingButStillEarnsXp() {
        val stored = emptyStored(stepsDone = mapOf("s1u01" to setOf(UnitStep.LESSON_1)))
        val plan = plan(lesson(), stored)
        assertNull(plan.newStep)
        assertNull(plan.reward.labelUnlocked)
        assertTrue(plan.addedXp > 0)
    }

    @Test
    fun sixthStepUnlocksTheLabelOnce() {
        val done = UnitStep.entries.dropLast(1).toSet()
        val stored = emptyStored(stepsDone = mapOf("s1u01" to done))
        val plan = plan(lesson(step = UnitStep.OPERATION), stored)
        assertEquals("s1u01", plan.reward.labelUnlocked)

        val again = plan(lesson(step = UnitStep.OPERATION), emptyStored(stepsDone = mapOf("s1u01" to UnitStep.entries.toSet())))
        assertNull(again.reward.labelUnlocked)
    }

    @Test
    fun finishingEveryUnitOfAStageUnlocksTheNext() {
        val done = UnitStep.entries.dropLast(1).toSet()
        val plan = plan(lesson(step = UnitStep.OPERATION), emptyStored(stepsDone = mapOf("s1u01" to done)))
        assertEquals(2, plan.unlockedStage)
    }

    @Test
    fun examAtEightyPercentUnlocksTheNextStage() {
        val exam = lesson(unitId = "", step = null, correct = 20, total = 24, kind = SessionKind.EXAM, source = "exam:1")
        assertEquals(2, plan(exam).unlockedStage)
    }

    @Test
    fun examBelowEightyPercentUnlocksNothing() {
        val exam = lesson(unitId = "", step = null, correct = 19, total = 24, kind = SessionKind.EXAM, source = "exam:1")
        assertEquals(1, plan(exam).unlockedStage)
    }

    @Test
    fun goalIsReportedOnlyWhenTodayCrossesIt() {
        val first = plan(lesson(correct = 10, total = 10), emptyStored(todayXp = 0), goal = 1)
        assertTrue(first.reward.goalReached)

        val second = plan(lesson(correct = 10, total = 10), emptyStored(todayXp = 500), goal = 40)
        assertFalse(second.reward.goalReached)
    }

    @Test
    fun rankUpIsReportedWhenXpCrossesARankBoundary() {
        val plan = plan(lesson(correct = 10, total = 10), emptyStored(xp = 149))
        val rankUp = plan.reward.rankUp
        assertTrue(rankUp != null && rankUp.minXp > 149)
    }

    @Test
    fun orderPaysItsRewardOnceWhenItReachesTarget() {
        val order = DailyOrders.forDay(today, hasReviews = false, speaking = false).first()
        val nearlyDone = mapOf(order.type to OrderProgress(progress = order.target, rewarded = false))

        val paid = plan(lesson(), emptyStored(todayOrders = nearlyDone))
        assertTrue(paid.reward.ordersCompleted.any { it.type == order.type })
        assertTrue(paid.addedXp >= order.reward)

        val alreadyPaid = mapOf(order.type to OrderProgress(progress = order.target, rewarded = true))
        val repeat = plan(lesson(), emptyStored(todayOrders = alreadyPaid))
        assertFalse(repeat.reward.ordersCompleted.any { it.type == order.type })
    }
}
