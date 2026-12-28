package app.legenda.core.data

import androidx.room.withTransaction
import app.legenda.core.data.db.CardEntity
import app.legenda.core.data.db.CipherEntity
import app.legenda.core.data.db.DayEntity
import app.legenda.core.data.db.GameEntity
import app.legenda.core.data.db.LegendaDatabase
import app.legenda.core.data.db.OrderEntity
import app.legenda.core.data.db.StepEntity
import app.legenda.core.data.db.TotalsEntity
import app.legenda.core.data.logic.DayTotals
import app.legenda.core.data.logic.FinishInput
import app.legenda.core.data.logic.FinishPlanner
import app.legenda.core.data.logic.OrderProgress
import app.legenda.core.data.logic.ProgressAssembler
import app.legenda.core.data.logic.StoredProgress
import app.legenda.core.data.logic.Totals
import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.progress.OrderType
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.progress.SessionReward
import app.legenda.core.engine.progress.StreakState
import app.legenda.core.engine.srs.Fsrs
import app.legenda.core.engine.srs.Grade
import app.legenda.core.engine.srs.MemoryState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext

class RoomProgressRepository(
    private val db: LegendaDatabase,
    private val course: CourseRepository,
    private val settingsSource: SettingsRepository,
    private val clock: AppClock,
    private val days: AppDays,
    private val onChanged: () -> Unit = {},
) : ProgressRepository {

    private val cardDao = db.cards()
    private val dayDao = db.days()
    private val stepDao = db.steps()
    private val orderDao = db.orders()
    private val gameDao = db.games()
    private val cipherDao = db.cipher()
    private val totalsDao = db.totals()

    override val state: Flow<ProgressState> = combine(
        combine(
            cardDao.observeAll(),
            dayDao.observeAll(),
            stepDao.observeAll(),
            orderDao.observeAll(),
            totalsDao.observe(),
        ) { cards, dayRows, stepRows, orderRows, totals ->
            RawRows(cards, dayRows, stepRows, orderRows, totals)
        },
        combine(gameDao.observeAll(), cipherDao.observeAll()) { games, cipher -> RawMeta(games, cipher) },
        settingsSource.settings,
        ticks(),
        indexFlow(),
    ) { rows, meta, appSettings, _, index ->
        val today = days.today()
        ProgressAssembler.assemble(
            now = clock.nowMillis(),
            today = today,
            index = index,
            stored = buildStored(today, rows, meta),
            speaking = appSettings.speaking,
        )
    }.distinctUntilChanged()

    override suspend fun recordAnswer(wordId: String, grade: Grade) {
        db.withTransaction {
            val next = Fsrs.next(cardDao.find(wordId)?.toMemory(), grade, clock.nowMillis())
            cardDao.upsert(next.toEntity(wordId))
        }
        onChanged()
    }

    override suspend fun memory(wordId: String): MemoryState? = cardDao.find(wordId)?.toMemory()

    override suspend fun due(limit: Int): List<CardInfo> {
        val index = course.index()
        return cardInfos(cardDao.due(clock.nowMillis(), limit), index)
    }

    override suspend fun learned(): List<CardInfo> = cardInfos(cardDao.all(), course.index())

    override suspend fun weakest(limit: Int): List<CardInfo> = cardInfos(cardDao.weakest(limit), course.index())

    override suspend fun finish(result: SessionResult): SessionReward {
        val index = course.index()
        val appSettings = settingsSource.settings.first()
        val reward = db.withTransaction {
            val today = days.today()
            val rows = readRows()
            val meta = readMeta()
            val stored = buildStored(today, rows, meta)
            val plan = FinishPlanner.plan(
                FinishInput(
                    result = result,
                    today = today,
                    index = index,
                    stored = stored,
                    dailyGoalXp = appSettings.dailyGoalXp,
                    speaking = appSettings.speaking,
                    hasReviews = stored.cards.isNotEmpty(),
                ),
            )
            val streak = plan.streak
            totalsDao.upsert(
                TotalsEntity(
                    id = TotalsEntity.ROW_ID,
                    xp = plan.xp,
                    streakCount = streak.count,
                    streakBest = streak.best,
                    streakLastDay = streak.lastDay,
                    safeHouses = streak.safeHouses,
                    coveredDays = streak.coveredDays.encode(),
                    unlockedStage = plan.unlockedStage,
                ),
            )
            val day = dayDao.find(today)
            dayDao.upsert(
                DayEntity(
                    epochDay = today,
                    xp = (day?.xp ?: 0) + plan.addedXp,
                    minutesMs = (day?.minutesMs ?: 0L) + result.durationMs,
                    correct = (day?.correct ?: 0) + result.correct,
                    total = (day?.total ?: 0) + result.total,
                ),
            )
            plan.newStep?.let { (unitId, step) -> stepDao.insert(StepEntity(unitId, step.name)) }
            orderDao.upsert(
                plan.orderProgress.map { (type, progress) ->
                    OrderEntity(today, type.name, progress.progress, progress.rewarded)
                },
            )
            plan.reward
        }
        onChanged()
        return reward
    }

    override suspend fun finishCipher(groupId: String) {
        db.withTransaction { cipherDao.insert(CipherEntity(groupId)) }
        onChanged()
    }

    override suspend fun setStageUnlocked(stage: Int) {
        db.withTransaction {
            val current = totalsDao.find() ?: TotalsEntity.empty()
            totalsDao.upsert(current.copy(unlockedStage = maxOf(current.unlockedStage, stage)))
        }
        onChanged()
    }

    override suspend fun submitScore(game: String, score: Int): Boolean {
        val improved = db.withTransaction {
            val best = gameDao.find(game)?.best ?: 0
            if (score > best) {
                gameDao.upsert(GameEntity(game, score))
                true
            } else {
                false
            }
        }
        onChanged()
        return improved
    }

    override suspend fun reset() {
        withContext(Dispatchers.IO) { db.clearAllTables() }
        onChanged()
    }

    /** Re-emits when the local day or the number of due cards changes, checked once a minute. */
    private fun ticks(): Flow<Unit> = flow {
        var last: Pair<Long, Int>? = null
        while (true) {
            val key = days.today() to cardDao.countDue(clock.nowMillis())
            if (key != last) {
                last = key
                emit(Unit)
            }
            delay(TICK_INTERVAL_MS)
        }
    }

    private fun indexFlow(): Flow<CourseIndex> = flow { emit(course.index()) }

    private suspend fun readRows(): RawRows = RawRows(
        cards = cardDao.all(),
        days = dayDao.all(),
        steps = stepDao.all(),
        orders = orderDao.all(),
        totals = totalsDao.find(),
    )

    private suspend fun readMeta(): RawMeta = RawMeta(games = gameDao.all(), cipher = cipherDao.all())

    private fun cardInfos(rows: List<CardEntity>, index: CourseIndex): List<CardInfo> {
        val words = index.words.associateBy { it.id }
        return rows.mapNotNull { row -> words[row.wordId]?.let { CardInfo(it, row.toMemory()) } }
    }

    private companion object {
        const val TICK_INTERVAL_MS = 60_000L
    }
}

private data class RawRows(
    val cards: List<CardEntity>,
    val days: List<DayEntity>,
    val steps: List<StepEntity>,
    val orders: List<OrderEntity>,
    val totals: TotalsEntity?,
)

private data class RawMeta(val games: List<GameEntity>, val cipher: List<CipherEntity>)

private fun buildStored(today: Long, rows: RawRows, meta: RawMeta): StoredProgress {
    val totals = rows.totals
    return StoredProgress(
        cards = rows.cards.associate { it.wordId to it.toMemory() },
        days = rows.days.associate { it.epochDay to DayTotals(it.xp, it.minutesMs) },
        stepsDone = rows.steps
            .mapNotNull { row -> UnitStep.entries.firstOrNull { it.name == row.step }?.let { row.unitId to it } }
            .groupBy({ it.first }, { it.second })
            .mapValues { it.value.toSet() },
        todayOrders = rows.orders
            .filter { it.epochDay == today }
            .mapNotNull { row ->
                OrderType.entries.firstOrNull { it.name == row.type }
                    ?.let { it to OrderProgress(row.progress, row.rewarded) }
            }
            .toMap(),
        totals = if (totals == null) {
            Totals(0, StreakState(0, 0, null, 0, emptySet()), TotalsEntity.FIRST_STAGE)
        } else {
            Totals(
                xp = totals.xp,
                streak = StreakState(
                    count = totals.streakCount,
                    best = totals.streakBest,
                    lastDay = totals.streakLastDay,
                    safeHouses = totals.safeHouses,
                    coveredDays = decodeDays(totals.coveredDays),
                ),
                unlockedStage = totals.unlockedStage,
            )
        },
        games = meta.games.associate { it.name to it.best },
        cipherDone = meta.cipher.map { it.groupId }.toSet(),
    )
}

private fun Set<Long>.encode(): String = joinToString(",")

private fun decodeDays(raw: String): Set<Long> =
    raw.split(',').mapNotNull { it.trim().toLongOrNull() }.toSet()

private fun CardEntity.toMemory(): MemoryState =
    MemoryState(stability, difficulty, reps, lapses, lastReview, due)

private fun MemoryState.toEntity(wordId: String): CardEntity =
    CardEntity(wordId, stability, difficulty, reps, lapses, lastReview, due)
