package app.legenda.feature.session

import app.legenda.core.engine.model.DrillModel
import app.legenda.core.engine.model.Sentence
import app.legenda.core.engine.model.Word
import app.legenda.core.engine.session.Exercise
import app.legenda.core.engine.srs.Grade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionEngineTest {

    private val hi = Word("s1u01w01", "привет", "hi", "phrase")
    private val bye = Word("s1u01w02", "пока", "bye", "phrase")
    private val cat = Word("s1u01w03", "кот", "cat", "noun", gender = "m")
    private val dog = Word("s1u01w04", "собака", "dog", "noun", gender = "f")
    private val sentence = Sentence("s1u01s01", "Меня́ зову́т А́нна.", "My name is Anna.", "Меня́", listOf("Я", "Мне", "Мной"))

    private fun meaning(id: String, word: Word, answer: Int = 0, expectedMs: Long = 4_000L) =
        Exercise.PickMeaning(id, word.id, expectedMs, word, listOf("hi", "bye", "cat", "dog"), answer)

    private fun teach(id: String, word: Word) = Exercise.Teach(id, word.id, 6_000L, word, null)

    private fun drill(id: String) = Exercise.DrillCard(
        id = id, wordId = null, expectedMs = 4_500L, instruction = "Swap.", model = DrillModel("а", "б"),
        cue = "кот", choices = listOf("а", "б", "в", "г"), answer = 1, limitMs = 9_000L,
    )

    private fun speak(id: String) = Exercise.Speak(id, hi.id, 8_000L, sentence)

    private fun engine(items: List<Exercise>, requeue: Boolean = true, now: Long = 0L) =
        SessionEngine(items, requeue).also { it.start(now) }

    @Test
    fun wrongItemComesBackAfterFourOthers() {
        val e = engine(listOf(meaning("a", hi), meaning("b", bye), meaning("c", cat), meaning("d", dog), meaning("e", hi), meaning("f", bye)))
        e.ready(0, audible = false)
        assertEquals(false, e.choose(3, 1_000)?.correct)
        e.next(1_000)
        val order = mutableListOf<String>()
        repeat(5) {
            order += e.current!!.id
            e.ready(1_000, false)
            e.choose(e.current!!.let { (it as Exercise.PickMeaning).answer }, 1_000)
            e.next(1_000)
        }
        assertEquals(listOf("b", "c", "d", "e", "a"), order)
    }

    @Test
    fun wrongItemGoesToTheEndWhenTheQueueIsShort() {
        val e = engine(listOf(meaning("a", hi), meaning("b", bye)))
        e.choose(1, 500)
        e.next(500)
        assertEquals("b", e.current!!.id)
        e.choose(0, 600)
        e.next(600)
        assertEquals("a", e.current!!.id)
        e.choose(0, 700)
        e.next(700)
        assertTrue(e.isDone)
    }

    @Test
    fun examNeverRepeatsAWrongItem() {
        val e = engine(listOf(meaning("a", hi), meaning("b", bye)), requeue = false)
        e.choose(1, 500)
        e.next(500)
        assertEquals("b", e.current!!.id)
        e.choose(1, 600)
        e.next(600)
        assertTrue(e.isDone)
        assertEquals(2, e.total)
        assertEquals(0, e.correct)
    }

    @Test
    fun comboCountsFirstTryRunsAndResetsOnAMiss() {
        val items = listOf(hi, bye, cat, dog, hi, bye).mapIndexed { i, w -> meaning("m$i", w) }
        val e = engine(items)
        repeat(5) {
            e.choose(0, 100L * it)
            e.next(100L * it)
        }
        assertEquals(5, e.combo)
        assertEquals(5, e.bestCombo)
        e.choose(3, 900)
        e.next(900)
        assertEquals(0, e.combo)
        assertEquals(5, e.bestCombo)
        assertEquals(6, e.total)
        assertEquals(5, e.correct)
    }

    @Test
    fun teachCardsNeverCount() {
        val e = engine(listOf(teach("t", hi), meaning("m", bye, answer = 1)))
        e.gotIt(100)
        assertEquals(0, e.total)
        assertEquals("m", e.current!!.id)
        e.choose(1, 300)
        assertEquals(1, e.total)
        assertEquals(1, e.correct)
    }

    @Test
    fun progressNeverGoesBackwards() {
        val e = engine(listOf(meaning("a", hi), meaning("b", bye)))
        e.choose(1, 100)
        e.next(100)
        val afterWrong = e.progress
        e.choose(0, 200)
        e.next(200)
        assertTrue(e.progress >= afterWrong)
        assertEquals("a", e.current!!.id)
        e.choose(0, 300)
        e.next(300)
        assertTrue(e.isDone)
        assertEquals(1f, e.progress, 0f)
    }

    @Test
    fun aWrongWordIsRecordedOnceAndNeverAgain() {
        val e = engine(listOf(meaning("a", hi)))
        e.ready(0, false)
        e.choose(1, 1_000)
        assertEquals(listOf(Grade.AGAIN), e.drainRecords().map { it.grade })
        e.next(1_000)
        e.choose(0, 2_000)
        e.next(2_000)
        assertTrue(e.isDone)
        assertEquals(emptyList<Any>(), e.drainRecords())
    }

    @Test
    fun aCorrectFirstAnswerRecordsOnce() {
        val e = engine(listOf(meaning("a", hi)))
        e.ready(0, false)
        e.choose(0, 1_000)
        assertEquals(1, e.drainRecords().size)
    }

    @Test
    fun fastAnswersAreEasyGrades() {
        val e = engine(listOf(meaning("a", hi)))
        e.ready(0, false)
        e.choose(0, 1_000)
        assertEquals(1, e.fastAnswers)
    }

    @Test
    fun latencyStartsWhenTheItemIsReady() {
        val e = engine(listOf(meaning("a", hi)), now = 0)
        e.ready(5_000, false)
        e.choose(0, 5_500)
        assertEquals(1, e.fastAnswers)
    }

    @Test
    fun typoIsCorrectAndHard() {
        val item = Exercise.TypeWord("t", hi.id, 7_000L, hi)
        val e = engine(listOf(item))
        val out = e.typed("пливет", 1_000)
        assertNotNull(out)
        assertTrue(out!!.correct)
        assertTrue(out.typo)
        assertEquals(listOf(Grade.HARD), e.drainRecords().map { it.grade })
        assertEquals(1, e.correct)
    }

    @Test
    fun wrongTypingIsAgainAndComesBack() {
        val e = engine(listOf(Exercise.TypeWord("t", hi.id, 7_000L, hi)))
        val out = e.typed("кот", 1_000)
        assertEquals(false, out?.correct)
        assertEquals(listOf(Grade.AGAIN), e.drainRecords().map { it.grade })
        e.next(1_000)
        assertEquals("t", e.current?.id)
    }

    @Test
    fun hintedCorrectAnswerIsHard() {
        val e = engine(listOf(Exercise.TypeWord("t", hi.id, 7_000L, hi)))
        e.ready(0, false)
        e.markHinted()
        e.typed("привет", 1_000)
        assertEquals(listOf(Grade.HARD), e.drainRecords().map { it.grade })
    }

    @Test
    fun matchGradesGoodWhenFlawless() {
        val pairs = listOf(hi, bye, cat)
        val e = engine(listOf(Exercise.Match("m", null, 25_000L, pairs)))
        listOf(0, 1, 2).forEach { i ->
            e.matchLeft(i, 100L)
            e.matchRight(i, 200L)
        }
        assertTrue(e.outcome!!.correct)
        assertEquals(setOf(Grade.GOOD), e.drainRecords().map { it.grade }.toSet())
        assertEquals(1, e.total)
    }

    @Test
    fun matchMarksOnlyTheWordsInAMismatchAsAgain() {
        val pairs = listOf(hi, bye, cat)
        val e = engine(listOf(Exercise.Match("m", null, 25_000L, pairs)))
        e.matchLeft(0, 100)
        assertNull(e.matchRight(1, 200))
        e.matchLeft(0, 300)
        e.matchRight(0, 400)
        e.matchLeft(1, 500)
        e.matchRight(1, 600)
        val out = e.matchLeft(2, 700) ?: e.matchRight(2, 800)
        assertNotNull(out)
        assertFalse(out!!.correct)
        val grades = e.drainRecords().associate { it.wordId to it.grade }
        assertEquals(Grade.AGAIN, grades[hi.id])
        assertEquals(Grade.AGAIN, grades[bye.id])
        assertEquals(Grade.GOOD, grades[cat.id])
    }

    @Test
    fun aWrongMatchComesBackWithoutRecordingAgain() {
        val pairs = listOf(hi, bye)
        val e = engine(listOf(Exercise.Match("m", null, 25_000L, pairs)))
        e.matchLeft(0, 100)
        e.matchRight(1, 200)
        e.matchLeft(0, 300)
        e.matchRight(0, 400)
        assertNull(e.outcome)
        e.matchLeft(1, 500)
        val first = e.matchRight(1, 600)
        assertEquals(false, first?.correct)
        assertEquals(2, e.drainRecords().size)
        e.next(700)
        assertEquals("m", e.current?.id)
        e.matchLeft(0, 800)
        e.matchRight(0, 900)
        e.matchLeft(1, 1_000)
        val second = e.matchRight(1, 1_100)
        assertEquals(true, second?.correct)
        assertEquals(emptyList<Any>(), e.drainRecords())
        assertEquals(1, e.total)
        assertEquals(0, e.correct)
    }

    @Test
    fun timeoutIsSlowNotWrongAndNeverComesBack() {
        val e = engine(listOf(drill("d")))
        val out = e.timeout(9_000)
        assertNotNull(out)
        assertTrue(out!!.timedOut)
        assertFalse(out.correct)
        assertEquals(0, e.combo)
        assertEquals(1, e.total)
        e.next(9_000)
        assertTrue(e.isDone)
        assertEquals(emptyList<Any>(), e.drainRecords())
    }

    @Test
    fun aWrongDrillCardIsRepeated() {
        val e = engine(listOf(drill("d")))
        assertEquals(false, e.choose(0, 1_000)?.correct)
        e.next(1_000)
        assertEquals("d", e.current?.id)
    }

    @Test
    fun speakingGivesOneRetryBeforeTheVerdict() {
        val e = engine(listOf(speak("s"), meaning("m", bye)))
        assertNull(e.spoke(50, 1_000))
        assertTrue(e.speakRetryOpen)
        assertEquals(listOf(Grade.AGAIN), e.drainRecords().map { it.grade })
        val second = e.spoke(90, 2_000)
        assertEquals(true, second?.correct)
        assertEquals(0, e.combo)
        assertEquals(1, e.total)
        assertEquals(0, e.correct)
        assertEquals(1, e.spoken)
    }

    @Test
    fun speakingPassesOnTheFirstAttempt() {
        val e = engine(listOf(speak("s")))
        assertEquals(true, e.spoke(100, 1_000)?.correct)
        assertEquals(1, e.correct)
        assertEquals(1, e.combo)
    }

    @Test
    fun cantTalkSkipsSpeakingItemsWithoutCounting() {
        val e = engine(listOf(meaning("m", hi), speak("s1"), meaning("n", bye), speak("s2")))
        e.choose(0, 500)
        e.next(500)
        e.cantTalk(600)
        assertTrue(e.speakDisabled)
        assertEquals("n", e.current?.id)
        e.choose(0, 700)
        e.next(700)
        assertTrue(e.isDone)
        assertEquals(2, e.total)
    }

    @Test
    fun skippedItemsLeaveTheTotalAndTheProgressDenominator() {
        val e = engine(listOf(speak("s"), meaning("m", hi)))
        e.skipCurrent(100)
        assertEquals("m", e.current?.id)
        e.choose(0, 200)
        e.next(200)
        assertTrue(e.isDone)
        assertEquals(1, e.total)
        assertEquals(1f, e.progress, 0f)
    }

    @Test
    fun listeningCountsOnlyAudibleAnswers() {
        val listen = Exercise.ListenPick("l", hi.id, 4_000L, hi, listOf("привет", "пока", "кот", "собака"), 0)
        val e = engine(listOf(listen, listen.copy(id = "l2")))
        e.ready(0, audible = false)
        e.choose(0, 100)
        e.next(100)
        e.ready(100, audible = true)
        e.choose(0, 200)
        assertEquals(1, e.listened)
    }

    @Test
    fun wordlessItemsWriteNoGrade() {
        val cloze = Exercise.Cloze("c", null, 5_000L, sentence, "", " ", listOf("Меня́", "Я"), 0)
        val e = engine(listOf(cloze))
        e.choose(1, 100)
        assertEquals(emptyList<Any>(), e.drainRecords())
    }

    @Test
    fun rightWordsInAnotherOrderAreWrongAndSaidSo() {
        val build = Exercise.Build("b", null, 8_000L, sentence, listOf("Меня́", "зову́т", "А́нна", "Мной"), listOf("Меня́", "зову́т", "А́нна"), false)
        val e = engine(listOf(build))
        val out = e.build(listOf("зову́т", "Меня́", "А́нна"), 100)
        assertEquals(false, out?.correct)
        assertEquals(true, out?.reordered)
        e.next(100)
        assertEquals(false, e.build(listOf("Меня́", "А́нна", "Мной"), 200)?.reordered)
    }

    @Test
    fun buildMatchesTheAnswerTokensInOrder() {
        val build = Exercise.Build("b", null, 8_000L, sentence, listOf("Меня́", "зову́т", "А́нна", "Мной"), listOf("Меня́", "зову́т", "А́нна"), false)
        val e = engine(listOf(build))
        assertEquals(false, e.build(listOf("зову́т", "Меня́", "А́нна"), 100)?.correct)
        e.next(100)
        assertEquals(true, e.build(listOf("Меня́", "зову́т", "А́нна"), 200)?.correct)
    }
}
