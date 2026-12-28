package app.legenda.core.data

import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.model.Word
import app.legenda.core.engine.progress.DailyOrder
import app.legenda.core.engine.progress.Rank
import app.legenda.core.engine.progress.StreakState
import app.legenda.core.engine.srs.MemoryState

data class CardInfo(val word: Word, val state: MemoryState)

data class ProgressState(
    val xp: Int,
    val todayXp: Int,
    val rank: Rank,
    val nextRank: Rank?,
    val streak: StreakState,
    val activeToday: Boolean,
    val orders: List<DailyOrder>,
    val dueCount: Int,
    val learnedCount: Int,
    /** Words whose stability is above 21 days. */
    val matureCount: Int,
    val stepsDone: Map<String, Set<UnitStep>>,
    val unlockedStage: Int,
    val currentUnitId: String,
    val nextStep: UnitStep,
    val cipherDone: Set<String>,
    /** XP for the last 7 days, oldest first. */
    val week: List<Int>,
    val stationBest: Int,
    val trayBest: Int,
    val minutesTotal: Int,
    /** Top 5 cards by lapses. */
    val hardest: List<CardInfo>,
)
