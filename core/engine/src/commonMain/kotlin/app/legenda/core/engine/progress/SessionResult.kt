package app.legenda.core.engine.progress

import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.session.SessionKind

data class SessionResult(
    val kind: SessionKind?,
    val source: String,
    val unitId: String?,
    val step: UnitStep?,
    val correct: Int,
    val total: Int,
    val fastAnswers: Int,
    val bestCombo: Int,
    val spoken: Int,
    val listened: Int,
    val durationMs: Long,
)

data class SessionReward(
    val xp: Int,
    val rankUp: Rank?,
    val streak: StreakState,
    val streakExtended: Boolean,
    val ordersCompleted: List<DailyOrder>,
    val labelUnlocked: String?,
    val goalReached: Boolean,
)
