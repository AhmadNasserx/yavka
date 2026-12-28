package app.legenda.core.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "cards", indices = [Index(value = ["due"], name = "index_cards_due")])
data class CardEntity(
    @PrimaryKey @ColumnInfo(name = "word_id") val wordId: String,
    val stability: Double,
    val difficulty: Double,
    val reps: Int,
    val lapses: Int,
    @ColumnInfo(name = "last_review") val lastReview: Long,
    val due: Long,
)

@Entity(tableName = "day_activity")
data class DayEntity(
    @PrimaryKey @ColumnInfo(name = "epoch_day") val epochDay: Long,
    val xp: Int,
    @ColumnInfo(name = "minutes_ms") val minutesMs: Long,
    val correct: Int,
    val total: Int,
)

@Entity(tableName = "steps_done", primaryKeys = ["unit_id", "step"])
data class StepEntity(
    @ColumnInfo(name = "unit_id") val unitId: String,
    /** Name of a UnitStep constant. */
    val step: String,
)

@Entity(tableName = "order_progress", primaryKeys = ["epoch_day", "type"])
data class OrderEntity(
    @ColumnInfo(name = "epoch_day") val epochDay: Long,
    /** Name of an OrderType constant. */
    val type: String,
    val progress: Int,
    val rewarded: Boolean,
)

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey val name: String,
    val best: Int,
)

@Entity(tableName = "cipher_done")
data class CipherEntity(
    @PrimaryKey @ColumnInfo(name = "group_id") val groupId: String,
)

@Entity(tableName = "totals")
data class TotalsEntity(
    @PrimaryKey val id: Int,
    val xp: Int,
    @ColumnInfo(name = "streak_count") val streakCount: Int,
    @ColumnInfo(name = "streak_best") val streakBest: Int,
    @ColumnInfo(name = "streak_last_day") val streakLastDay: Long?,
    @ColumnInfo(name = "safe_houses") val safeHouses: Int,
    /** Comma separated epoch days. */
    @ColumnInfo(name = "covered_days") val coveredDays: String,
    @ColumnInfo(name = "unlocked_stage") val unlockedStage: Int,
) {
    companion object {
        const val ROW_ID = 1
        const val FIRST_STAGE = 1

        fun empty(): TotalsEntity = TotalsEntity(
            id = ROW_ID,
            xp = 0,
            streakCount = 0,
            streakBest = 0,
            streakLastDay = null,
            safeHouses = 0,
            coveredDays = "",
            unlockedStage = FIRST_STAGE,
        )
    }
}
