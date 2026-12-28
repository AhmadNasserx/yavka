package app.legenda.feature.games.station

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class StationGameTest {

    private fun StationGame.answerRight(): StationOutcome {
        val round = nextRound()
        return submit(round.answer, spokenFully = true, quick = true)!!
    }

    private fun StationGame.answerWrong(): StationOutcome {
        val round = nextRound()
        val wrong = if (round.answer == "9999") "9998" else "9999"
        return submit(wrong, spokenFully = true, quick = false)!!
    }

    @Test
    fun aLevelRisesEveryFourRightRounds() {
        val game = StationGame(Random(1))
        assertEquals(1, game.level)
        repeat(3) { game.answerRight() }
        assertEquals(1, game.level)
        game.answerRight()
        assertEquals(2, game.level)
        repeat(4) { game.answerRight() }
        assertEquals(3, game.level)
        assertEquals(2, game.highestLevel)
    }

    @Test
    fun wrongRoundsDoNotRaiseTheLevel() {
        val game = StationGame(Random(2))
        repeat(2) { game.answerWrong() }
        assertEquals(1, game.level)
        assertEquals(1, game.lives)
    }

    @Test
    fun noNumberRepeatsInARow() {
        val game = StationGame(Random(3))
        var previous: String? = null
        repeat(800) {
            val round = game.nextRound()
            assertNotEquals(previous, round.answer)
            previous = round.answer
            game.submit(round.answer, spokenFully = true, quick = true)
        }
    }

    @Test
    fun threeWrongRoundsEndTheGame() {
        val game = StationGame(Random(4))
        repeat(2) { game.answerWrong() }
        assertFalse(game.isOver)
        game.answerWrong()
        assertTrue(game.isOver)
        assertEquals(0, game.lives)
        assertEquals(3, game.missed.size)
    }

    @Test
    fun rightRoundAwardsTenTimesTheLevel() {
        val game = StationGame(Random(5))
        val outcome = game.answerRight()
        assertTrue(outcome.correct)
        assertEquals(10, outcome.award)
        assertEquals(10, game.score)
    }

    @Test
    fun theFirstAgainIsFreeAndEachLaterReplayCostsHalfTheRound() {
        val free = StationGame(Random(6))
        val one = free.nextRound()
        free.replay()
        assertEquals(0, free.paidReplays())
        assertEquals(10, free.submit(one.answer, spokenFully = true, quick = true)!!.award)

        val paid = StationGame(Random(6))
        val two = paid.nextRound()
        paid.replay()
        paid.replay()
        assertEquals(1, paid.paidReplays())
        assertEquals(5, paid.submit(two.answer, spokenFully = true, quick = true)!!.award)

        val costly = StationGame(Random(6))
        val three = costly.nextRound()
        repeat(3) { costly.replay() }
        assertEquals(0, costly.submit(three.answer, spokenFully = true, quick = true)!!.award)
    }

    @Test
    fun wrongRoundsAreKeptInOrderForTheResult() {
        val game = StationGame(Random(7))
        val first = game.nextRound()
        game.submit("12345", spokenFully = true, quick = false)
        val second = game.nextRound()
        game.submit("12345", spokenFully = true, quick = false)
        assertEquals(listOf(first, second), game.missed)
    }

    @Test
    fun quickRoundsAndHeardRoundsAreCountedHonestly() {
        val game = StationGame(Random(8))
        val round = game.nextRound()
        game.submit(round.answer, spokenFully = false, quick = true)
        assertEquals(0, game.heard)
        assertEquals(1, game.quickRounds)
        assertEquals(1, game.answered)

        val next = game.nextRound()
        game.submit(next.answer, spokenFully = true, quick = false)
        assertEquals(1, game.heard)
        assertEquals(1, game.quickRounds)
    }

    @Test
    fun comboCountsRightRoundsInARow() {
        val game = StationGame(Random(9))
        repeat(3) { game.answerRight() }
        game.answerWrong()
        game.answerRight()
        assertEquals(1, game.combo)
        assertEquals(3, game.bestCombo)
    }

    @Test
    fun submittingWithoutAnOpenRoundDoesNothing() {
        val game = StationGame(Random(10))
        assertNull(game.submit("1", spokenFully = true, quick = true))
        assertEquals(0, game.answered)
    }
}
