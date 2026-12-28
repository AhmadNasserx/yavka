package app.legenda.feature.games.logic

import app.legenda.core.engine.text.RuNumbers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StationGameTest {

    @Test
    fun aRightAnswerScoresAndSpacesAndDashesAreIgnored() {
        val game = StationGame(seed = 1L)
        val digits = game.current.digits
        val typed = digits.chunked(1).joinToString(" - ")
        val verdict = game.answer(typed)
        assertTrue(verdict.correct)
        assertEquals(1, game.score)
        assertEquals(StationGame.LIVES, game.lives)
    }

    @Test
    fun threeMissesEndTheGame() {
        val game = StationGame(seed = 2L)
        repeat(StationGame.LIVES) {
            assertFalse(game.answer("x").correct)
            if (!game.over) game.next()
        }
        assertTrue(game.over)
        assertEquals(0, game.score)
    }

    @Test
    fun fiveRightAnswersRaiseTheLevelUpToTheLast() {
        val game = StationGame(seed = 3L)
        var ups = 0
        repeat(StationGame.PER_LEVEL * (StationGame.LEVELS.size + 2)) {
            if (game.answer(game.current.digits).levelUp) ups++
            game.next()
        }
        assertEquals(StationGame.LEVELS.lastIndex, game.level)
        assertEquals(StationGame.LEVELS.lastIndex, ups)
    }

    @Test
    fun everyLevelDrawsNumbersInItsRangeThatTheVoiceCanSay() {
        StationGame.LEVELS.forEachIndexed { index, band ->
            val game = StationGame(seed = index.toLong())
            repeat(StationGame.PER_LEVEL * index) { game.answer(game.current.digits); game.next() }
            repeat(40) {
                val t = game.next()
                assertEquals(band.count, t.numbers.size)
                assertTrue(t.numbers.all { it in band.from..band.to })
                assertTrue(t.digits.length <= StationGame.MAX_DIGITS)
                assertEquals(t.numbers.joinToString(", ") { RuNumbers.words(it) }, t.spoken)
            }
        }
    }

    @Test
    fun theSameTransmissionIsNotReadTwiceInARow() {
        val game = StationGame(seed = 9L)
        var previous = game.current.numbers
        repeat(200) {
            game.answer("")
            if (game.over) return
            val next = game.next().numbers
            assertFalse(next == previous)
            previous = next
        }
    }
}
