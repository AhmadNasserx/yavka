package app.legenda.feature.games.tray

import app.legenda.core.engine.model.TrayItem
import app.legenda.core.engine.model.TrayPack
import app.legenda.feature.games.ContentFiles
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlin.random.Random

class TrayGameTest {

    private val pack: TrayPack = Json { ignoreUnknownKeys = true }
        .decodeFromString(TrayPack.serializer(), ContentFiles.read("extras/tray.json"))

    @Test
    fun itemCountRisesByOneEveryTwoRoundsFromFiveToTwelve() {
        assertEquals(5, TrayGame.itemCount(1))
        assertEquals(5, TrayGame.itemCount(2))
        assertEquals(6, TrayGame.itemCount(3))
        assertEquals(6, TrayGame.itemCount(4))
        assertEquals(9, TrayGame.itemCount(9))
        assertEquals(12, TrayGame.itemCount(15))
        assertEquals(12, TrayGame.itemCount(100))
    }

    @Test
    fun memoriseTimeShrinksFromNineSecondsToFive() {
        assertEquals(9_000L, TrayGame.memoriseMs(1))
        assertEquals(8_500L, TrayGame.memoriseMs(2))
        assertEquals(5_000L, TrayGame.memoriseMs(9))
        assertEquals(5_000L, TrayGame.memoriseMs(40))
    }

    @Test
    fun everySetHasTwelveConcreteItemsWithUniqueWordsAndEmoji() {
        pack.sets.forEach { set ->
            assertEquals(set.id, 12, set.items.size)
            assertEquals(set.id, 12, set.items.map { it.ru }.distinct().size)
            assertEquals(set.id, 12, set.items.map { it.emoji }.distinct().size)
        }
    }

    @Test
    fun roundsDealTheRightCountFromOneSet() {
        val game = TrayGame(pack.sets, Random(1))
        repeat(20) {
            val round = game.nextRound()
            assertEquals(TrayGame.itemCount(round.number), round.items.size)
            assertEquals(round.items.size, round.items.map { it.ru }.distinct().size)
            assertTrue(pack.sets.any { set -> round.items.all { it in set.items } })
        }
    }

    @Test
    fun unusableEmojiAreNeverDealt() {
        val dropped = setOf("🔑", "☕", "🦊")
        val game = TrayGame(pack.sets, Random(2)) { it.emoji !in dropped }
        repeat(30) {
            val round = game.nextRound()
            assertTrue(round.items.none { it.emoji in dropped })
        }
    }

    @Test
    fun aGameWithoutEnoughUsableItemsIsRefused() {
        assertThrows(IllegalArgumentException::class.java) {
            TrayGame(pack.sets, Random(3)) { false }
        }
    }

    @Test
    fun setsWithFewerThanFiveUsableItemsAreNotDealt() {
        val set = pack.sets.first()
        val keep = set.items.take(3).map { it.emoji }.toSet()
        val only = listOf(set.copy(items = set.items.filter { it.emoji in keep }))
        assertThrows(IllegalArgumentException::class.java) {
            TrayGame(only, Random(4))
        }
    }

    @Test
    fun questionsRotateTheirOrderFromRoundToRound() {
        val game = TrayGame(pack.sets, Random(5))
        val kinds = (1..3).map { game.nextRound().questions.map { it.kind } }
        assertEquals(listOf(TrayQuestionKind.GONE, TrayQuestionKind.PICK, TrayQuestionKind.NAME), kinds[0])
        assertEquals(listOf(TrayQuestionKind.PICK, TrayQuestionKind.NAME, TrayQuestionKind.GONE), kinds[1])
        assertEquals(listOf(TrayQuestionKind.NAME, TrayQuestionKind.GONE, TrayQuestionKind.PICK), kinds[2])
    }

    @Test
    fun goneQuestionsOnlyOfferWordsOfItemsThatAreStillOnTheTray() {
        val game = TrayGame(pack.sets, Random(6))
        repeat(60) {
            val round = game.nextRound()
            round.questions.filter { it.kind == TrayQuestionKind.GONE }.forEach { question ->
                assertTrue(question.target in round.items)
                val remaining = round.items.filter { it != question.target }
                assertEquals(TrayGame.CHOICES, question.choices.size)
                assertEquals(TrayGame.CHOICES, question.choices.map { it.ru }.distinct().size)
                question.choices.filter { it != question.target }.forEach { choice ->
                    assertTrue("distractor is still on the tray", choice in remaining)
                }
                assertEquals(question.target, question.choices[question.answer])
            }
        }
    }

    @Test
    fun pickQuestionsAskWhatWasOnTheTrayAndOfferNothingElseThatWas() {
        val game = TrayGame(pack.sets, Random(7))
        repeat(60) {
            val round = game.nextRound()
            round.questions.filter { it.kind == TrayQuestionKind.PICK }.forEach { question ->
                assertTrue(question.target in round.items)
                assertEquals(question.target, question.choices[question.answer])
                val onTrayWords = round.items.map { it.ru }.toSet()
                val onTrayEmoji = round.items.map { it.emoji }.toSet()
                question.choices.filter { it != question.target }.forEach { choice ->
                    assertFalse("${choice.ru} was on the tray", choice.ru in onTrayWords)
                    assertFalse("${choice.emoji} was on the tray", choice.emoji in onTrayEmoji)
                }
                assertEquals(TrayGame.CHOICES, question.choices.map { it.ru }.distinct().size)
            }
        }
    }

    @Test
    fun nameQuestionsOfferWordsOfTheTrayWithOneMeaningEach() {
        val game = TrayGame(pack.sets, Random(8))
        repeat(60) {
            val round = game.nextRound()
            round.questions.filter { it.kind == TrayQuestionKind.NAME }.forEach { question ->
                assertTrue(question.target in round.items)
                assertTrue(question.choices.all { it in round.items })
                assertEquals(TrayGame.CHOICES, question.choices.map { it.emoji }.distinct().size)
                assertEquals(TrayGame.CHOICES, question.choices.map { it.ru }.distinct().size)
            }
        }
    }

    @Test
    fun rightAnswerScoresTenPlusASpeedBonusCappedAtFive() {
        val game = TrayGame(pack.sets, Random(9))
        val question = game.nextRound().questions.first { it.kind == TrayQuestionKind.NAME }
        val quick = game.answer(question, question.answer, elapsedMs = 0L, timed = true)
        assertTrue(quick.correct)
        assertEquals(5, quick.bonus)
        assertEquals(15, quick.points)
        assertTrue(quick.fast)

        val slow = game.answer(question, question.answer, elapsedMs = 10_000L, timed = true)
        assertEquals(0, slow.bonus)
        assertEquals(10, slow.points)
        assertFalse(slow.fast)
    }

    @Test
    fun untimedAnswersGetNoSpeedBonus() {
        val game = TrayGame(pack.sets, Random(10))
        val question = game.nextRound().questions.first()
        val outcome = game.answer(question, question.answer, elapsedMs = 100L, timed = false)
        assertEquals(0, outcome.bonus)
        assertEquals(10, outcome.points)
        assertTrue(outcome.fast)
    }

    @Test
    fun wrongAnswersCostALifeAndThreeEndTheGame() {
        val game = TrayGame(pack.sets, Random(11))
        val round = game.nextRound()
        val question = round.questions.first()
        val wrong = (question.answer + 1) % question.choices.size
        val outcome = game.answer(question, wrong, elapsedMs = 100L, timed = true)
        assertFalse(outcome.correct)
        assertEquals(0, outcome.points)
        assertEquals(TrayGame.LIVES - 1, game.lives)

        repeat(2) { game.answer(question, wrong, elapsedMs = 100L, timed = true) }
        assertTrue(game.isOver)
        assertEquals(listOf(question.target), game.missed)
    }

    @Test
    fun comboAndCountsTrackRightAnswers() {
        val game = TrayGame(pack.sets, Random(12))
        val questions = game.nextRound().questions
        game.answer(questions[0], questions[0].answer, elapsedMs = 100L, timed = true)
        game.answer(questions[1], questions[1].answer, elapsedMs = 100L, timed = true)
        game.answer(questions[2], (questions[2].answer + 1) % 4, elapsedMs = 100L, timed = true)
        assertEquals(2, game.correct)
        assertEquals(3, game.answered)
        assertEquals(2, game.fastAnswers)
        assertEquals(2, game.bestCombo)
        assertEquals(0, game.combo)
    }

    @Test
    fun missedWordsAreListedOnceEachInOrder() {
        val game = TrayGame(pack.sets, Random(13))
        val round = game.nextRound()
        val first = round.questions[0]
        val second = round.questions[1]
        val wrong = { q: TrayQuestion -> (q.answer + 1) % q.choices.size }
        game.answer(first, wrong(first), elapsedMs = 0L, timed = true)
        game.answer(second, wrong(second), elapsedMs = 0L, timed = true)
        game.answer(first, wrong(first), elapsedMs = 0L, timed = true)
        assertEquals(listOf(first.target, second.target).distinctBy { it.ru }, game.missed)
    }

    @Test
    fun everyDealtRoundKeepsWordsAndEmojiUnambiguous() {
        val game = TrayGame(pack.sets, Random(14))
        repeat(40) {
            val items: List<TrayItem> = game.nextRound().items
            assertEquals(items.size, items.map { it.ru }.distinct().size)
            assertEquals(items.size, items.map { it.emoji }.distinct().size)
        }
    }
}
