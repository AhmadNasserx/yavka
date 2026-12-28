package app.legenda.core.engine.srs

object Fsrs {
    const val TARGET_RETENTION = 0.9

    fun next(state: MemoryState?, grade: Grade, now: Long): MemoryState = TODO()

    fun retrievability(state: MemoryState, now: Long): Double = TODO()

    /** Wrong is AGAIN; hinted or slower than 2x expected is HARD; faster than 0.6x expected is EASY; otherwise GOOD. */
    fun grade(correct: Boolean, latencyMs: Long, expectedMs: Long, hinted: Boolean): Grade = TODO()
}
