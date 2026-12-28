package app.legenda.core.engine.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechScorerTest {

    @Test
    fun blankExpectedScoresZero() {
        val score = SpeechScorer.score("привет", "  ")
        assertEquals(0, score.percent)
        assertEquals(emptyList<WordHit>(), score.words)
    }

    @Test
    fun exactSpeechScoresFullyAndKeepsStress() {
        val score = SpeechScorer.score("привет как дела", "приве\u0301т, как дела\u0301?")
        assertEquals(100, score.percent)
        assertEquals(
            listOf(
                WordHit("приве\u0301т", true),
                WordHit("как", true),
                WordHit("дела\u0301", true),
            ),
            score.words,
        )
    }

    @Test
    fun blankHeardScoresZeroWithoutHits() {
        val score = SpeechScorer.score("", "мама мыла раму")
        assertEquals(0, score.percent)
        assertTrue(score.words.none { it.hit })
        assertEquals(3, score.words.size)
    }

    @Test
    fun missingWordLowersPercentWithRounding() {
        val score = SpeechScorer.score("мама раму", "мама мыла раму")
        assertEquals(67, score.percent)
        assertEquals(listOf(true, false, true), score.words.map { it.hit })
    }

    @Test
    fun wrongOrderOnlyCountsOneWordOfTheAlignment() {
        val score = SpeechScorer.score("три два один", "один два три")
        assertEquals(33, score.percent)
    }

    @Test
    fun nearMatchOfLongWordCounts() {
        val score = SpeechScorer.score("мошина", "машина")
        assertEquals(100, score.percent)
    }

    @Test
    fun shortWordNeedsExactMatch() {
        val score = SpeechScorer.score("дон", "дом")
        assertEquals(0, score.percent)
        assertFalse(score.words.single().hit)
    }

    @Test
    fun digitsInHeardAreSpelledOut() {
        val score = SpeechScorer.score("25 рублей", "двадцать пять рублей")
        assertEquals(100, score.percent)
    }

    @Test
    fun digitsInExpectedAreSpelledOut() {
        val score = SpeechScorer.score("двадцать пять", "25")
        assertEquals(100, score.percent)
        assertEquals(listOf("два\u0301дцать", "пять"), score.words.map { it.word })
    }

    @Test
    fun largeDigitsAreKeptAsTheyAre() {
        val score = SpeechScorer.score("12345", "12345")
        assertEquals(100, score.percent)
    }

    @Test
    fun hitsAreMarkedOnExpectedWords() {
        val score = SpeechScorer.score("мама", "мама мыла раму")
        assertEquals(33, score.percent)
        assertEquals(
            listOf(WordHit("мама", true), WordHit("мыла", false), WordHit("раму", false)),
            score.words,
        )
    }
}
