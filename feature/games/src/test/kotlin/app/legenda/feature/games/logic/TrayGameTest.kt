package app.legenda.feature.games.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrayGameTest {
    private val sets = GameContentFiles.trays().sets

    @Test
    fun everyShippedTrayHasEnoughDistinctItems() {
        assertTrue(sets.isNotEmpty())
        sets.forEach { set ->
            assertTrue(set.id, set.items.size >= TrayGame.MIN_ITEMS)
            assertEquals(set.id, set.items.size, set.items.map { it.ru }.toSet().size)
        }
    }

    @Test
    fun roundsGrowFasterAndCycleTheQuestions() {
        val game = TrayGame(sets, seed = 4L)
        var previousLook = Long.MAX_VALUE
        repeat(12) { i ->
            val round = game.round
            assertEquals(i + 1, round.number)
            assertEquals(TrayAsk.entries[i % TrayAsk.entries.size], round.ask)
            assertTrue(round.showMs <= previousLook)
            assertTrue(round.showMs >= TrayGame.SHORTEST_LOOK_MS)
            assertTrue(round.tray.size in TrayGame.MIN_ITEMS..TrayGame.MAX_ITEMS)
            previousLook = round.showMs
            game.answer(round.answerIndex)
            game.next()
        }
        assertEquals(12, game.score)
    }

    @Test
    fun eachQuestionHasFourDistinctOptionsWithOneRightAnswer() {
        val game = TrayGame(sets, seed = 5L)
        repeat(30) {
            val round = game.round
            assertEquals(TrayGame.OPTIONS, round.options.size)
            assertEquals(TrayGame.OPTIONS, round.options.map { it.ru }.toSet().size)
            assertTrue(round.answerIndex >= 0)
            when (round.ask) {
                TrayAsk.GONE -> {
                    assertFalse(round.target in round.after)
                    assertEquals(round.tray.size - 1, round.after.size)
                    assertTrue(round.options.all { it in round.tray })
                }
                TrayAsk.WAS_THERE -> assertEquals(1, round.options.count { option -> round.tray.any { it.ru == option.ru } })
                TrayAsk.NAME -> assertTrue(round.options.all { it in round.tray })
            }
            game.answer(round.answerIndex)
            game.next()
        }
    }

    @Test
    fun threeWrongAnswersEndTheRun() {
        val game = TrayGame(sets, seed = 6L)
        repeat(TrayGame.LIVES) {
            assertFalse(game.answer((game.round.answerIndex + 1) % TrayGame.OPTIONS))
            if (!game.over) game.next()
        }
        assertTrue(game.over)
    }
}
