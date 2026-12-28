package app.legenda.core.data.logic

import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.progress.OrderType
import app.legenda.core.engine.progress.StreakState
import app.legenda.core.engine.srs.MemoryState

internal const val GAME_STATION = "station"
internal const val GAME_TRAY = "tray"

internal data class DayTotals(val xp: Int, val minutesMs: Long)

internal data class OrderProgress(val progress: Int, val rewarded: Boolean)

internal data class Totals(val xp: Int, val streak: StreakState, val unlockedStage: Int)

/** Everything the pure logic needs, already read from storage. */
internal data class StoredProgress(
    val cards: Map<String, MemoryState>,
    val days: Map<Long, DayTotals>,
    val stepsDone: Map<String, Set<UnitStep>>,
    /** Order rows of the current day only. */
    val todayOrders: Map<OrderType, OrderProgress>,
    val totals: Totals,
    val games: Map<String, Int>,
    val cipherDone: Set<String>,
) {
    /**
     * Reviews count from the day after the first practised day, and only with cards. Today's activity never
     * switches them on, so the daily orders stay the same for the whole day.
     */
    fun hasReviews(today: Long): Boolean = days.keys.any { it < today } && cards.isNotEmpty()
}
