package app.legenda.core.engine.progress

object Streaks {
    /** Missed days consume safe houses automatically; one is earned at every 7 day milestone. */
    fun onActivity(s: StreakState, today: Long): StreakState = TODO()

    fun current(s: StreakState, today: Long): StreakState = TODO()
}
