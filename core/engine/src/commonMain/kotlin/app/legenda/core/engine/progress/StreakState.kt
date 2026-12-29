package app.legenda.core.engine.progress

/** safeHouses is the number of streak freezes held, 0..2. */
data class StreakState(
    val count: Int,
    val best: Int,
    val lastDay: Long?,
    val safeHouses: Int,
    val coveredDays: Set<Long>,
)
