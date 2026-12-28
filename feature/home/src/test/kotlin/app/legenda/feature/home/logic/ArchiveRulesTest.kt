package app.legenda.feature.home.logic

import app.legenda.core.engine.model.Word
import app.legenda.core.engine.srs.MemoryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class ArchiveRulesTest {
    private val day = 86_400_000L
    private fun memory(stability: Double, due: Long = 0L, lapses: Int = 0, difficulty: Double = 5.0) =
        MemoryState(stability, difficulty, reps = 3, lapses = lapses, lastReview = 0L, due = due)

    @Test
    fun strengthStepsFromStability() {
        assertEquals(1, ArchiveRules.strength(memory(1.0)))
        assertEquals(2, ArchiveRules.strength(memory(3.0)))
        assertEquals(3, ArchiveRules.strength(memory(10.0)))
        assertEquals(4, ArchiveRules.strength(memory(30.0)))
    }

    @Test
    fun filtersUseDueTimeStrengthAndDifficulty() {
        val now = 10 * day
        assertTrue(ArchiveRules.matches(ArchiveFilter.FADING, memory(3.0, due = now - 1), now))
        assertFalse(ArchiveRules.matches(ArchiveFilter.FADING, memory(3.0, due = now + day), now))
        assertTrue(ArchiveRules.matches(ArchiveFilter.SOLID, memory(12.0), now))
        assertFalse(ArchiveRules.matches(ArchiveFilter.SOLID, memory(3.0), now))
        assertTrue(ArchiveRules.matches(ArchiveFilter.DIFFICULT, memory(3.0, lapses = 2), now))
        assertTrue(ArchiveRules.matches(ArchiveFilter.DIFFICULT, memory(3.0, difficulty = 8.0), now))
        assertFalse(ArchiveRules.matches(ArchiveFilter.DIFFICULT, memory(3.0), now))
        assertTrue(ArchiveRules.matches(ArchiveFilter.ALL, memory(1.0), now))
    }

    private val word = Word("s1u01w01", "при́вет", "hi", "phrase")

    @Test
    fun searchIgnoresStressAndMapsYo() {
        assertTrue(ArchiveRules.matchesQuery("привет", word))
        assertTrue(ArchiveRules.matchesQuery("пр\u0301ивет", word))
        val yo = Word("s1u02w01", "ёлка", "fir tree", "noun")
        assertTrue(ArchiveRules.matchesQuery("елка", yo))
        assertTrue(ArchiveRules.matchesQuery("ёлк", yo))
    }

    @Test
    fun searchMatchesEnglishInAnyCase() {
        assertTrue(ArchiveRules.matchesQuery("HI", word))
        assertFalse(ArchiveRules.matchesQuery("bye", word))
        assertTrue(ArchiveRules.matchesQuery("   ", word))
    }

    @Test
    fun nextReviewInPlainWords() {
        assertEquals("today", ArchiveRules.nextReviewPhrase(0))
        assertEquals("today", ArchiveRules.nextReviewPhrase(-3))
        assertEquals("tomorrow", ArchiveRules.nextReviewPhrase(1))
        assertEquals("in 5 days", ArchiveRules.nextReviewPhrase(5))
        assertEquals("in about 3 weeks", ArchiveRules.nextReviewPhrase(21))
        assertEquals("in about 2 weeks", ArchiveRules.nextReviewPhrase(14))
        assertEquals("in about 3 months", ArchiveRules.nextReviewPhrase(90))
    }

    @Test
    fun dayDeltaCountsCalendarDays() {
        val utc = ZoneId.of("UTC")
        val now = 1_000 * day + 23 * 3_600_000L
        assertEquals(1L, ArchiveRules.dayDelta(1_001 * day + 1_000L, now, utc))
    }
}
