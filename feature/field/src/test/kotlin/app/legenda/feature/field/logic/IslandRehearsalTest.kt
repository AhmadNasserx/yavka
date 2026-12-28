package app.legenda.feature.field.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandRehearsalTest {

    private fun fadedThrough(lines: Int = 2): IslandRehearsal = IslandRehearsal(lines).startFade()
        .nextFadePass().nextFadePass().nextFadePass()

    @Test
    fun readingComesFirstThenFadingThenRecallThenDone() {
        var r = IslandRehearsal(2)
        assertEquals(RehearsalPhase.READ, r.phase)
        r = r.startFade()
        assertEquals(RehearsalPhase.FADE, r.phase)
        assertEquals(1, r.fadePass)
        r = r.nextFadePass().nextFadePass()
        assertEquals(3, r.fadePass)
        r = r.nextFadePass()
        assertEquals(RehearsalPhase.RECALL, r.phase)
        assertEquals(0, r.current)
    }

    @Test
    fun listeningIsCountedPerLineOnce() {
        val r = IslandRehearsal(3).listenedTo(0).listenedTo(0).listenedTo(2).listenedTo(9)
        assertEquals(2, r.listened)
    }

    @Test
    fun peekingTogglesAndIsClearedByThePass() {
        val fading = IslandRehearsal(2).startFade().togglePeek(1)
        assertEquals(setOf(1), fading.peeked)
        val both = fading.togglePeek(0)
        assertEquals(setOf(0, 1), both.peeked)
        assertEquals(setOf(1), both.togglePeek(0).peeked)
        assertEquals(emptySet<Int>(), fading.nextFadePass().peeked)
        assertEquals(IslandRehearsal(2), IslandRehearsal(2).togglePeek(0))
    }

    @Test
    fun backFromFadeGoesToReading() {
        val back = IslandRehearsal(2).startFade().backToRead()
        assertEquals(RehearsalPhase.READ, back.phase)
        assertEquals(back, back.backToRead())
    }

    @Test
    fun aSpeechScoreOfSeventyOrMoreIsManaged() {
        val r = fadedThrough().scored(70)
        assertTrue(r.recalled[0]!!.managed)
        assertTrue(r.recalled[0]!!.spoken)
        val low = fadedThrough().scored(69)
        assertFalse(low.recalled[0]!!.managed)
    }

    @Test
    fun gotItAndNotYetAreSelfRatingsWithoutSpeech() {
        val got = fadedThrough().rated(gotIt = true)
        assertEquals(Recalled(managed = true, spoken = false), got.recalled[0])
        val notYet = fadedThrough().rated(gotIt = false)
        assertEquals(Recalled(managed = false, spoken = false), notYet.recalled[0])
    }

    @Test
    fun aLineCannotBeRecordedTwiceAndTheCursorNeedsARecordedLineToAdvance() {
        val scored = fadedThrough().scored(90)
        assertEquals(scored, scored.scored(10))
        assertEquals(fadedThrough(), fadedThrough().advance())
        val advanced = scored.advance()
        assertEquals(1, advanced.cursor)
        assertNull(advanced.recalled[1])
        assertFalse(advanced.currentRecorded)
    }

    @Test
    fun finishingTheLastLineIsDoneAndCountsManagedAndSpoken() {
        var r = fadedThrough(lines = 3).scored(100).advance()
        r = r.rated(gotIt = false).advance()
        r = r.scored(75).advance()
        assertTrue(r.isDone)
        assertNull(r.current)
        assertEquals(2, r.managed)
        assertEquals(2, r.spoken)
    }

    @Test
    fun revealIsOnlyForTheCurrentRecallLine() {
        assertFalse(IslandRehearsal(2).reveal().revealed)
        assertTrue(fadedThrough().reveal().revealed)
    }
}
