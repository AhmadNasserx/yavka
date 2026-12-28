package app.legenda.widget

import app.legenda.core.engine.model.Word
import app.legenda.core.engine.srs.MemoryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PocketLogicTest {

    private fun word(id: String) = Word(id = id, ru = "слово", en = "word", pos = "noun")

    private val a = word("s1u01w01")
    private val b = word("s1u01w02")
    private val c = word("s1u01w03")

    private fun card(word: Word, source: PocketSource, revealed: Boolean) =
        PocketCard(word = word, source = source, revealed = revealed)

    @Test
    fun firstDueSkipsTheWordJustGraded() {
        assertEquals(b, PocketLogic.firstDue(listOf(a, b), after = a.id))
        assertNull(PocketLogic.firstDue(listOf(a), after = a.id))
        assertNull(PocketLogic.firstDue(emptyList(), after = null))
    }

    @Test
    fun followingWrapsAroundCourseOrder() {
        assertEquals(b, PocketLogic.following(listOf(a, b, c), after = a.id))
        assertEquals(a, PocketLogic.following(listOf(a, b, c), after = c.id))
    }

    @Test
    fun followingStartsAtTheFirstWordWhenUnknown() {
        assertEquals(a, PocketLogic.following(listOf(a, b), after = null))
        assertEquals(a, PocketLogic.following(listOf(a, b), after = "missing"))
        assertNull(PocketLogic.following(emptyList(), after = a.id))
    }

    @Test
    fun revealOnlyOnceForTheShownWord() {
        assertTrue(PocketLogic.canReveal(card(a, PocketSource.DUE, revealed = false), a.id))
        assertFalse(PocketLogic.canReveal(card(a, PocketSource.DUE, revealed = true), a.id))
        assertFalse(PocketLogic.canReveal(card(a, PocketSource.DUE, revealed = false), b.id))
        assertFalse(PocketLogic.canReveal(null, a.id))
    }

    @Test
    fun gradesOnlyRevealedDueCards() {
        assertTrue(PocketLogic.canGrade(card(a, PocketSource.DUE, revealed = true), a.id))
        assertFalse(PocketLogic.canGrade(card(a, PocketSource.DUE, revealed = false), a.id))
        assertFalse(PocketLogic.canGrade(card(a, PocketSource.PRACTICE, revealed = true), a.id))
        assertFalse(PocketLogic.canGrade(card(a, PocketSource.DUE, revealed = true), b.id))
        assertFalse(PocketLogic.canGrade(null, a.id))
    }

    @Test
    fun doubleTapOnAnAlreadyGradedCardIsIgnored() {
        val afterGrading = card(b, PocketSource.DUE, revealed = false)
        assertFalse(PocketLogic.canGrade(afterGrading, a.id))
        assertFalse(PocketLogic.canAdvance(afterGrading, a.id))
    }

    @Test
    fun advancesOnlyRevealedPracticeOrPreviewCards() {
        assertTrue(PocketLogic.canAdvance(card(a, PocketSource.PRACTICE, revealed = true), a.id))
        assertTrue(PocketLogic.canAdvance(card(a, PocketSource.PREVIEW, revealed = true), a.id))
        assertFalse(PocketLogic.canAdvance(card(a, PocketSource.PRACTICE, revealed = false), a.id))
        assertFalse(PocketLogic.canAdvance(card(a, PocketSource.DUE, revealed = true), a.id))
        assertFalse(PocketLogic.canAdvance(null, a.id))
    }

    @Test
    fun aMemoryIsDueOnlyWhenItsTimeHasCome() {
        val now = 1_000L
        assertTrue(PocketLogic.isDue(memory(due = 1_000L), now))
        assertTrue(PocketLogic.isDue(memory(due = 500L), now))
        assertFalse(PocketLogic.isDue(memory(due = 1_001L), now))
        assertFalse(PocketLogic.isDue(null, now))
    }

    @Test
    fun aDueCardStaysOnlyWhileItsWordIsStillDue() {
        assertFalse(needsReplacement(card(a, PocketSource.DUE, revealed = true), isDue = true))
        assertTrue(needsReplacement(card(a, PocketSource.DUE, revealed = true), isDue = false))
        assertTrue(needsReplacement(card(a, PocketSource.DUE, revealed = false), isDue = false))
    }

    @Test
    fun anUnrevealedPracticeCardIsReplacedWhenAWordIsDue() {
        assertTrue(needsReplacement(card(a, PocketSource.PRACTICE, revealed = false), hasDue = true))
        assertFalse(needsReplacement(card(a, PocketSource.PRACTICE, revealed = false), hasDue = false))
        assertFalse(needsReplacement(card(a, PocketSource.PRACTICE, revealed = true), hasDue = true))
    }

    @Test
    fun aPreviewCardIsReplacedOnceLearnedWordsExist() {
        assertTrue(needsReplacement(card(a, PocketSource.PREVIEW, revealed = true), hasLearned = true))
        assertTrue(needsReplacement(card(a, PocketSource.PREVIEW, revealed = false), hasDue = true))
        assertFalse(needsReplacement(card(a, PocketSource.PREVIEW, revealed = false), hasDue = false, hasLearned = false))
    }

    private fun memory(due: Long) = MemoryState(
        stability = 1.0,
        difficulty = 5.0,
        reps = 1,
        lapses = 0,
        lastReview = 0L,
        due = due,
    )

    private fun needsReplacement(
        card: PocketCard,
        isDue: Boolean = false,
        hasDue: Boolean = false,
        hasLearned: Boolean = false,
    ) = PocketLogic.needsReplacement(card, isDue = isDue, hasDueWords = hasDue, hasLearnedWords = hasLearned)
}
