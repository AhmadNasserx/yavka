package app.legenda.feature.games.cipher

import app.legenda.core.engine.model.Letter
import app.legenda.core.engine.model.Pair2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CipherEngineTest {

    private val a = letter("a", "А", "а", "like a in father", "a hook")
    private val k = letter("k", "К", "к", "like k in sky", "a hook")
    private val m = letter("m", "М", "м", "like m in map", "a hook")
    private val o = letter("o", "О", "о", "like o in more", "a hook")
    private val t = letter("t", "Т", "т", "like t in stop", "a hook")

    private fun letter(id: String, upper: String, lower: String, sound: String, hint: String) = Letter(
        id = id, upper = upper, lower = lower, translit = id, sound = sound, hint = hint,
        words = listOf(Pair2("а́том", "atom")), confusable = listOf("Д"),
    )

    private fun quiz(target: Letter, block: Int, answer: Int = 0): Quiz = Quiz(
        kind = QuizKind.SOUND_TO_LETTER,
        target = target,
        choices = listOf(
            Choice(target.upper, target, ""),
            Choice("X", k, "note"),
            Choice("Y", m, "note"),
        ),
        answer = answer,
        block = block,
    )

    private fun decode(block: Int): DecodeItem = DecodeItem(Pair2("кот", "cat"), listOf("cat", "dog", "fish"), 0, block)

    @Test
    fun rightAnswersCountFirstTryAndFinishTheSession() {
        val engine = CipherEngine(listOf(LetterCard(a, 0), quiz(a, 0), quiz(k, 0)))
        engine.start(0)
        assertTrue(engine.current is LetterCard)
        engine.next(100)
        assertEquals(1, engine.finished)

        val first = engine.answer(0, 1_000)!!
        assertTrue(first.correct)
        assertFalse(first.requeued)
        engine.next(1_100)

        engine.answer(0, 1_200)
        engine.next(1_300)

        assertTrue(engine.isDone)
        assertEquals(2, engine.answered)
        assertEquals(2, engine.correct)
        assertEquals(2, engine.fastAnswers)
        assertEquals(engine.size, engine.finished)
    }

    @Test
    fun wrongAnswerComesBackThreeItemsLater() {
        val plan = listOf(quiz(a, 0), quiz(k, 0), quiz(m, 0), quiz(o, 0), quiz(t, 0))
        val engine = CipherEngine(plan)
        engine.start(0)

        val wrong = engine.answer(1, 100)!!
        assertFalse(wrong.correct)
        assertTrue(wrong.requeued)
        engine.next(200)
        assertEquals("k", (engine.current as Quiz).target.id)

        engine.answer(0, 300)
        engine.next(400)
        engine.answer(0, 500)
        engine.next(600)
        assertEquals("a", (engine.current as Quiz).target.id)
    }

    @Test
    fun retryRightCountsNothingButFinishesTheItem() {
        val engine = CipherEngine(listOf(quiz(a, 0), quiz(k, 0)))
        engine.start(0)
        engine.answer(2, 100)
        engine.next(200)
        engine.answer(0, 300)
        engine.next(400)
        engine.answer(0, 500)
        engine.next(600)
        engine.answer(0, 700)
        engine.next(800)

        assertTrue(engine.isDone)
        assertEquals(2, engine.answered)
        assertEquals(1, engine.correct)
        assertEquals(1, engine.combo)
        assertEquals(engine.size, engine.finished)
    }

    @Test
    fun wrongFirstTryBreaksTheComboAndTheBestComboIsKept() {
        val engine = CipherEngine(listOf(quiz(a, 0), quiz(k, 0), quiz(m, 0), quiz(o, 0)))
        engine.start(0)
        listOf(0, 0, 0).forEach { choice ->
            engine.answer(choice, 100)
            engine.next(200)
        }
        assertEquals(3, engine.combo)
        engine.answer(1, 300)
        engine.next(400)
        assertEquals(0, engine.combo)
        assertEquals(3, engine.bestCombo)
    }

    @Test
    fun decodeWrongIsNotRequeuedAndCountsAsFinished() {
        val engine = CipherEngine(listOf(decode(1)))
        engine.start(0)
        val verdict = engine.answer(1, 100)!!
        assertFalse(verdict.correct)
        assertFalse(verdict.requeued)
        engine.next(200)
        assertTrue(engine.isDone)
        assertEquals(1, engine.answered)
        assertEquals(0, engine.correct)
        assertEquals(1, engine.finished)
    }

    @Test
    fun retryStaysInsideItsBatch() {
        val engine = CipherEngine(listOf(quiz(a, 0), quiz(k, 1), quiz(m, 1)))
        engine.start(0)
        engine.answer(0, 50)
        engine.next(60)
        engine.answer(1, 100)
        engine.next(200)
        assertEquals("m", (engine.current as Quiz).target.id)
        engine.answer(0, 300)
        engine.next(400)
        assertEquals("k", (engine.current as Quiz).target.id)
    }

    @Test
    fun secondAnswerAndAnswersOnCardsAreIgnored() {
        val engine = CipherEngine(listOf(LetterCard(a, 0), quiz(k, 0)))
        engine.start(0)
        assertNull(engine.answer(0, 10))
        engine.next(20)
        assertEquals(0, engine.answered)
        assertTrue(engine.answer(0, 30) != null)
        assertNull(engine.answer(1, 40))
        assertEquals(1, engine.answered)
    }

    @Test
    fun nextIsIgnoredUntilTheQuizIsAnswered() {
        val engine = CipherEngine(listOf(quiz(a, 0), quiz(k, 0)))
        engine.start(0)
        engine.next(10)
        assertEquals("a", (engine.current as Quiz).target.id)
    }

    @Test
    fun slowRightAnswersAreNotFast() {
        val engine = CipherEngine(listOf(quiz(a, 0), quiz(k, 0)))
        engine.start(0)
        engine.answer(0, CipherEngine.FAST_LIMIT_MS + 1)
        engine.next(CipherEngine.FAST_LIMIT_MS + 2)
        engine.answer(0, CipherEngine.FAST_LIMIT_MS + 2 + CipherEngine.FAST_LIMIT_MS + 1)
        assertEquals(2, engine.correct)
        assertEquals(0, engine.fastAnswers)
    }
}
