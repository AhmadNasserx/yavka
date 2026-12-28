package app.legenda.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CardDao {
    @Query("SELECT * FROM cards WHERE word_id = :wordId")
    suspend fun find(wordId: String): CardEntity?

    @Upsert
    suspend fun upsert(card: CardEntity)

    @Query("SELECT * FROM cards ORDER BY due ASC")
    suspend fun all(): List<CardEntity>

    @Query("SELECT * FROM cards ORDER BY due ASC")
    fun observeAll(): Flow<List<CardEntity>>

    @Query("SELECT COUNT(*) FROM cards")
    suspend fun count(): Int

    @Query("SELECT * FROM cards WHERE due <= :now ORDER BY due ASC LIMIT :limit")
    suspend fun due(now: Long, limit: Int): List<CardEntity>

    @Query("SELECT COUNT(*) FROM cards WHERE due <= :now")
    suspend fun countDue(now: Long): Int

    @Query("SELECT * FROM cards ORDER BY lapses DESC, stability ASC LIMIT :limit")
    suspend fun weakest(limit: Int): List<CardEntity>
}

@Dao
interface DayDao {
    @Query("SELECT * FROM day_activity WHERE epoch_day = :day")
    suspend fun find(day: Long): DayEntity?

    @Upsert
    suspend fun upsert(day: DayEntity)

    @Query("SELECT * FROM day_activity")
    suspend fun all(): List<DayEntity>

    @Query("SELECT * FROM day_activity")
    fun observeAll(): Flow<List<DayEntity>>
}

@Dao
interface StepDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(step: StepEntity)

    @Query("SELECT * FROM steps_done")
    suspend fun all(): List<StepEntity>

    @Query("SELECT * FROM steps_done")
    fun observeAll(): Flow<List<StepEntity>>
}

@Dao
interface OrderDao {
    @Upsert
    suspend fun upsert(orders: List<OrderEntity>)

    @Query("SELECT * FROM order_progress")
    suspend fun all(): List<OrderEntity>

    @Query("SELECT * FROM order_progress")
    fun observeAll(): Flow<List<OrderEntity>>
}

@Dao
interface GameDao {
    @Query("SELECT * FROM games WHERE name = :name")
    suspend fun find(name: String): GameEntity?

    @Upsert
    suspend fun upsert(game: GameEntity)

    @Query("SELECT * FROM games")
    suspend fun all(): List<GameEntity>

    @Query("SELECT * FROM games")
    fun observeAll(): Flow<List<GameEntity>>
}

@Dao
interface CipherDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(group: CipherEntity)

    @Query("SELECT * FROM cipher_done")
    suspend fun all(): List<CipherEntity>

    @Query("SELECT * FROM cipher_done")
    fun observeAll(): Flow<List<CipherEntity>>
}

@Dao
interface TotalsDao {
    @Query("SELECT * FROM totals WHERE id = 1")
    suspend fun find(): TotalsEntity?

    @Upsert
    suspend fun upsert(totals: TotalsEntity)

    @Query("SELECT * FROM totals WHERE id = 1")
    fun observe(): Flow<TotalsEntity?>
}
