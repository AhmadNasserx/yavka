package app.legenda.feature.games.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CipherQuizTest {
    private val alphabet = GameContentFiles.alphabet()
    private val all = alphabet.groups.flatMap { it.letters }

    @Test
    fun everyGroupGetsFourDistinctOptionsPerQuestion() {
        alphabet.groups.forEach { group ->
            val questions = CipherQuiz.questions(group, all, seed = 1L)
            assertTrue(group.id, questions.size >= group.letters.size * 2)
            questions.forEach { q ->
                assertEquals("${group.id} ${q.prompt}", CipherQuiz.OPTIONS, q.options.size)
                assertEquals("${group.id} ${q.prompt}", q.options.size, q.options.toSet().size)
                assertTrue(q.answer in q.options.indices)
            }
        }
    }

    @Test
    fun answersMatchTheContent() {
        val group = alphabet.groups.first()
        val questions = CipherQuiz.questions(group, all, seed = 2L)
        questions.filter { it.ask == CipherAsk.DECODE }.forEach { q ->
            val pair = group.decode.first { it.ru == q.prompt }
            assertEquals(pair.en, q.options[q.answer])
        }
        questions.filter { it.ask == CipherAsk.LETTER_TO_SOUND }.forEach { q ->
            val letter = group.letters.first { "${it.upper} ${it.lower}" == q.prompt }
            assertEquals(letter.translit, q.options[q.answer])
        }
        assertEquals(CipherQuiz.DECODE_COUNT, questions.count { it.ask == CipherAsk.DECODE })
    }

    @Test
    fun theSameSeedGivesTheSameQuiz() {
        val group = alphabet.groups[1]
        assertEquals(CipherQuiz.questions(group, all, 7L), CipherQuiz.questions(group, all, 7L))
    }

    @Test
    fun longestRunCountsTheBestStreak() {
        assertEquals(3, longestRun(listOf(true, false, true, true, true, false, true)))
        assertEquals(0, longestRun(emptyList()))
    }
}
