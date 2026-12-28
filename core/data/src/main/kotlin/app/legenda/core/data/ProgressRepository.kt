package app.legenda.core.data

import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.progress.SessionReward
import app.legenda.core.engine.srs.Grade
import app.legenda.core.engine.srs.MemoryState
import kotlinx.coroutines.flow.Flow

interface ProgressRepository {
    val state: Flow<ProgressState>

    /** Creates or updates the FSRS card for the word. */
    suspend fun recordAnswer(wordId: String, grade: Grade)

    suspend fun memory(wordId: String): MemoryState?

    suspend fun due(limit: Int): List<CardInfo>

    suspend fun learned(): List<CardInfo>

    suspend fun weakest(limit: Int): List<CardInfo>

    /** The only place that awards XP, streak, orders and steps. */
    suspend fun finish(result: SessionResult): SessionReward

    suspend fun finishCipher(groupId: String)

    suspend fun setStageUnlocked(stage: Int)

    /** game is "station" or "tray". Returns true when the score is a new best. */
    suspend fun submitScore(game: String, score: Int): Boolean

    suspend fun reset()
}
