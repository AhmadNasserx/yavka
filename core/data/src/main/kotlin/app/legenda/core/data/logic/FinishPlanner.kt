package app.legenda.core.data.logic

import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.progress.DailyOrder
import app.legenda.core.engine.progress.DailyOrders
import app.legenda.core.engine.progress.OrderType
import app.legenda.core.engine.progress.Ranks
import app.legenda.core.engine.progress.SessionReward
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.progress.StreakState
import app.legenda.core.engine.progress.Streaks
import app.legenda.core.engine.progress.XpRules
import app.legenda.core.engine.session.SessionKind

internal data class FinishInput(
    val result: SessionResult,
    val today: Long,
    val index: CourseIndex,
    val stored: StoredProgress,
    val dailyGoalXp: Int,
    val speaking: Boolean,
    val hasReviews: Boolean,
)

/** Everything one finished session changes. The repository writes it in one transaction. */
internal data class FinishPlan(
    val reward: SessionReward,
    /** New total XP. */
    val xp: Int,
    /** XP added to today, session and order rewards together. */
    val addedXp: Int,
    val unlockedStage: Int,
    val streak: StreakState,
    /** Unit and step to record, null when the step was already done or there is none. */
    val newStep: Pair<String, UnitStep>?,
    /** Progress of today's orders after this session. */
    val orderProgress: Map<OrderType, OrderProgress>,
)

internal object FinishPlanner {
    private const val EXAM_PREFIX = "exam:"
    private const val EXAM_PASS_PERCENT = 80

    fun plan(input: FinishInput): FinishPlan {
        val result = input.result
        val stored = input.stored
        val index = input.index
        val today = input.today
        val unitId = result.unitId

        val recordedStep: Pair<String, UnitStep>? = result.step?.let { step ->
            if (unitId != null && stored.stepsDone[unitId]?.contains(step) != true) unitId to step else null
        }
        // The engine pays the first-completion bonus only when a step is passed, so repeats pass null.
        val sessionXp = XpRules.xp(result.copy(step = recordedStep?.second))

        val orderProgress = LinkedHashMap<OrderType, OrderProgress>()
        val completed = mutableListOf<DailyOrder>()
        var orderRewardXp = 0
        for (order in DailyOrders.forDay(today, input.hasReviews, input.speaking)) {
            val before = stored.todayOrders[order.type] ?: OrderProgress(progress = 0, rewarded = false)
            val progress = before.progress + increment(order.type, result, sessionXp)
            val payNow = !before.rewarded && progress >= order.target
            if (payNow) {
                orderRewardXp += order.reward
                completed += order.copy(progress = progress)
            }
            orderProgress[order.type] = OrderProgress(progress = progress, rewarded = before.rewarded || payNow)
        }

        val addedXp = sessionXp + orderRewardXp
        val xpBefore = stored.totals.xp
        val xpAfter = xpBefore + addedXp
        val rankBefore = Ranks.of(xpBefore)
        val rankAfter = Ranks.of(xpAfter)
        val rankUp = rankAfter.takeIf { it.index > rankBefore.index }

        val todayBefore = stored.days[today]?.xp ?: 0
        val goalReached = todayBefore < input.dailyGoalXp && todayBefore + addedXp >= input.dailyGoalXp

        val streakBefore = Streaks.current(stored.totals.streak, today)
        val streak = Streaks.onActivity(stored.totals.streak, today)
        val streakExtended = streak.count > streakBefore.count

        val stepsAfter = recordedStep?.let { (unit, step) ->
            stored.stepsDone + (unit to stored.stepsDone[unit].orEmpty() + step)
        } ?: stored.stepsDone
        val label = recordedStep?.first?.takeIf { unit ->
            val total = UnitStep.entries.size
            stored.stepsDone[unit].orEmpty().size < total && stepsAfter[unit].orEmpty().size == total
        }

        val maxStage = CoursePath.maxStage(index)
        var unlockedStage = stored.totals.unlockedStage
        if (unitId != null) {
            val stage = CoursePath.stageOfUnit(index, unitId)
            if (stage != null && CoursePath.stageComplete(stage, stepsAfter)) {
                unlockedStage = maxOf(unlockedStage, minOf(stage.number + 1, maxStage))
            }
        }
        if (result.kind == SessionKind.EXAM && result.source.startsWith(EXAM_PREFIX)) {
            val examStage = result.source.removePrefix(EXAM_PREFIX).toIntOrNull()
            val passed = result.total > 0 && result.correct * 100 >= result.total * EXAM_PASS_PERCENT
            if (examStage != null && passed) {
                unlockedStage = maxOf(unlockedStage, minOf(examStage + 1, maxStage))
            }
        }

        return FinishPlan(
            reward = SessionReward(
                xp = addedXp,
                rankUp = rankUp,
                streak = streak,
                streakExtended = streakExtended,
                ordersCompleted = completed,
                labelUnlocked = label,
                goalReached = goalReached,
            ),
            xp = xpAfter,
            addedXp = addedXp,
            unlockedStage = unlockedStage,
            streak = streak,
            newStep = recordedStep,
            orderProgress = orderProgress,
        )
    }

    private fun increment(type: OrderType, result: SessionResult, sessionXp: Int): Int = when (type) {
        OrderType.EARN_XP -> sessionXp
        OrderType.REVIEW_WORDS -> if (result.kind == SessionKind.REVIEW) result.correct else 0
        OrderType.PERFECT_SESSION -> if (result.kind != null && result.total > 0 && result.correct == result.total) 1 else 0
        OrderType.LISTEN -> result.listened
        OrderType.SPEAK -> result.spoken
        OrderType.FAST_ANSWERS -> result.fastAnswers
        OrderType.FINISH_STEP -> if (result.step != null) 1 else 0
        OrderType.STATION_ROUND -> if (result.source == GAME_STATION) 1 else 0
    }
}
