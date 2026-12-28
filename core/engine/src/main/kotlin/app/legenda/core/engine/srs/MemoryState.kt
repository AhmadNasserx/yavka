package app.legenda.core.engine.srs

data class MemoryState(
    val stability: Double,
    val difficulty: Double,
    val reps: Int,
    val lapses: Int,
    val lastReview: Long,
    val due: Long,
)
