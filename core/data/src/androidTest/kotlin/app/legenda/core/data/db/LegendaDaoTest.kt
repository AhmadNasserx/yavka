package app.legenda.core.data.db

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegendaDaoTest {

    private lateinit var db: LegendaDatabase

    @Before
    fun open() {
        db = LegendaDatabase.inMemory(InstrumentationRegistry.getInstrumentation().targetContext)
    }

    @After
    fun close() {
        db.close()
    }

    private fun card(id: String, due: Long, lapses: Int = 0, stability: Double = 1.0) = CardEntity(
        wordId = id,
        stability = stability,
        difficulty = 5.0,
        reps = 1,
        lapses = lapses,
        lastReview = 0L,
        due = due,
    )

    @Test
    fun dueQueryReturnsOnlyDueCardsInDueOrder() = runBlocking {
        val cards = db.cards()
        cards.upsert(card("a", due = 300))
        cards.upsert(card("b", due = 100))
        cards.upsert(card("c", due = 500))

        assertEquals(listOf("b", "a"), cards.due(now = 300, limit = 10).map { it.wordId })
        assertEquals(1, cards.due(now = 300, limit = 1).size)
        assertEquals(2, cards.countDue(now = 300))
    }

    @Test
    fun weakestOrdersByLapsesThenStability() = runBlocking {
        val cards = db.cards()
        cards.upsert(card("steady", due = 0, lapses = 1, stability = 9.0))
        cards.upsert(card("shaky", due = 0, lapses = 1, stability = 2.0))
        cards.upsert(card("fine", due = 0, lapses = 0, stability = 1.0))

        assertEquals(listOf("shaky", "steady"), cards.weakest(2).map { it.wordId })
    }

    @Test
    fun upsertReplacesTheSameWord() = runBlocking {
        val cards = db.cards()
        cards.upsert(card("a", due = 1))
        cards.upsert(card("a", due = 2))
        assertEquals(1, cards.count())
        assertEquals(2L, cards.find("a")?.due)
    }

    @Test
    fun totalsRowIsAbsentUntilWritten() = runBlocking {
        assertNull(db.totals().find())
        db.totals().upsert(TotalsEntity.empty())
        assertEquals(TotalsEntity.FIRST_STAGE, db.totals().find()?.unlockedStage)
    }

    @Test
    fun stepInsertIsIdempotent() = runBlocking {
        val steps = db.steps()
        steps.insert(StepEntity("s1u01", "LESSON_1"))
        steps.insert(StepEntity("s1u01", "LESSON_1"))
        assertEquals(1, steps.all().size)
    }
}
