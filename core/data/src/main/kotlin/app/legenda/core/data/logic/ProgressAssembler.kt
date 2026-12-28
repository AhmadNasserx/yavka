package app.legenda.core.data.logic

import app.legenda.core.data.CardInfo
import app.legenda.core.data.ProgressState
import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.progress.DailyOrders
import app.legenda.core.engine.progress.Ranks
import app.legenda.core.engine.progress.Streaks

internal object ProgressAssembler {
    private const val MATURE_STABILITY_DAYS = 21.0
    private const val HARDEST_COUNT = 5
    private const val WEEK_DAYS = 7
    private const val MILLIS_PER_MINUTE = 60_000L

    fun assemble(
        now: Long,
        today: Long,
        index: CourseIndex,
        stored: StoredProgress,
        speaking: Boolean,
    ): ProgressState {
        val words = index.words.associateBy { it.id }
        val cardInfos = stored.cards.mapNotNull { (id, memory) -> words[id]?.let { CardInfo(it, memory) } }
        val hasReviews = stored.cards.isNotEmpty()
        val orders = DailyOrders.forDay(today, hasReviews, speaking).map { order ->
            order.copy(progress = stored.todayOrders[order.type]?.progress ?: 0)
        }
        val streak = Streaks.current(stored.totals.streak, today)
        val xp = stored.totals.xp
        val (currentUnitId, nextStep) = CoursePath.current(index, stored.totals.unlockedStage, stored.stepsDone)
        return ProgressState(
            xp = xp,
            todayXp = stored.days[today]?.xp ?: 0,
            rank = Ranks.of(xp),
            nextRank = Ranks.next(xp),
            streak = streak,
            activeToday = streak.lastDay == today,
            orders = orders,
            dueCount = stored.cards.values.count { it.due <= now },
            learnedCount = stored.cards.size,
            matureCount = stored.cards.values.count { it.stability > MATURE_STABILITY_DAYS },
            stepsDone = stored.stepsDone,
            unlockedStage = stored.totals.unlockedStage,
            currentUnitId = currentUnitId,
            nextStep = nextStep,
            cipherDone = stored.cipherDone,
            week = (WEEK_DAYS - 1 downTo 0).map { stored.days[today - it]?.xp ?: 0 },
            stationBest = stored.games[GAME_STATION] ?: 0,
            trayBest = stored.games[GAME_TRAY] ?: 0,
            minutesTotal = (stored.days.values.sumOf { it.minutesMs } / MILLIS_PER_MINUTE).toInt(),
            hardest = cardInfos
                .sortedWith(compareByDescending<CardInfo> { it.state.lapses }.thenBy { it.state.stability })
                .take(HARDEST_COUNT),
        )
    }
}
