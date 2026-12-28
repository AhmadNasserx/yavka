package app.legenda.feature.home.logic

import app.legenda.core.engine.model.Pair2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DecodeQuizTest {
    private val decode = (0 until 10).map { Pair2("слово$it", "word$it") }

    @Test
    fun threeQuestionsWithTheRightAnswerAtItsPosition() {
        val questions = DecodeQuiz.questions(decode)
        assertEquals(3, questions.size)
        questions.forEach { q ->
            assertEquals(3, q.choices.size)
            assertTrue(q.answer in q.choices.indices)
            assertEquals(q.choices.distinct().size, q.choices.size)
        }
        assertEquals("слово0", questions[0].ru)
        assertEquals("word0", questions[0].choices[questions[0].answer])
        assertEquals("word5", questions[1].choices[questions[1].answer])
    }

    @Test
    fun answersSpreadAcrossPositions() {
        val answers = DecodeQuiz.questions(decode).map { it.answer }
        assertEquals(listOf(0, 1, 2), answers)
    }
}
