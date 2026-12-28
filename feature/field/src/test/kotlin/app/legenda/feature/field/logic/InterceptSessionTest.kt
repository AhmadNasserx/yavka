package app.legenda.feature.field.logic

import app.legenda.core.engine.model.Line
import app.legenda.core.engine.model.Question
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InterceptSessionTest {

    private val questions = listOf(
        Question("one", listOf("a", "b", "c"), answer = 1),
        Question("two", listOf("a", "b", "c"), answer = 0),
        Question("three", listOf("a", "b", "c"), answer = 2),
    )

    @Test
    fun aQuestionLocksOnTheFirstTap() {
        val session = InterceptSession(questions).answer(1)
        assertEquals(InterceptAnswer(chosen = 1, correct = true), session.currentAnswer)
        val again = session.answer(0)
        assertEquals(session, again)
    }

    @Test
    fun wrongAnswerIsMarkedWrongAndDoesNotCount() {
        val session = InterceptSession(questions).answer(2)
        assertFalse(session.currentAnswer!!.correct)
        assertEquals(0, session.correct)
    }

    @Test
    fun theLearnerMovesOnOnlyAfterAnswering() {
        val fresh = InterceptSession(questions)
        assertEquals(fresh, fresh.next())
        val answered = fresh.answer(1).next()
        assertEquals(1, answered.cursor)
        assertNull(answered.currentAnswer)
    }

    @Test
    fun outOfRangeChoicesAreIgnored() {
        val session = InterceptSession(questions)
        assertEquals(session, session.answer(7))
        assertEquals(session, session.answer(-1))
    }

    @Test
    fun finishingAllQuestionsIsDoneAndCountsTheBestRun() {
        var session = InterceptSession(questions)
        session = session.answer(1).next()
        session = session.answer(0).next()
        session = session.answer(0).next()
        assertTrue(session.isDone)
        assertEquals(2, session.correct)
        assertEquals(2, session.bestCombo)
        assertEquals(null, session.current)
    }

    @Test
    fun bestComboIsTheLongestRunOfRightAnswers() {
        val many = List(5) { Question("q$it", listOf("a", "b", "c"), answer = 0) }
        var session = InterceptSession(many)
        listOf(0, 0, 1, 0, 0, 0).forEach { choice ->
            session = session.answer(choice)
            if (session.currentAnswer != null) session = session.next()
        }
        assertEquals(2, session.bestCombo)
    }

    @Test
    fun radioStaticFallsAwayWithEachReplay() {
        assertEquals(0.45f, RadioStatic.level(0), 0.0001f)
        assertEquals(0.3f, RadioStatic.level(1), 0.0001f)
        assertEquals(0.15f, RadioStatic.level(2), 0.0001f)
        assertEquals(0f, RadioStatic.level(3), 0.0001f)
        assertEquals(0f, RadioStatic.level(40), 0.0001f)
        assertEquals(0.45f, RadioStatic.level(-2), 0.0001f)
    }

    @Test
    fun theFirstSpeakerGetsVoiceZeroAndTheSecondVoiceOne() {
        val names = Speakers.names(listOf(Line("А", "x", "x"), Line("Б", "y", "y"), Line("А", "z", "z")))
        assertEquals(listOf("А", "Б"), names)
        val plan = Speakers.assign(names, voiceCount = 2)
        assertEquals(VoiceAssignment(voice = 0, rate = 1f), plan.getValue("А"))
        assertEquals(VoiceAssignment(voice = 1, rate = 1f), plan.getValue("Б"))
    }

    @Test
    fun withOneVoiceTheSecondSpeakerIsFasterOrSlowerButStillMapsToTheSameVoice() {
        val plan = Speakers.assign(listOf("А", "Б"), voiceCount = 1)
        assertEquals(0, plan.getValue("А").voice)
        assertEquals(0, plan.getValue("Б").voice)
        assertEquals(1f, plan.getValue("А").rate, 0.0001f)
        assertTrue(plan.getValue("Б").rate < 1f)
    }
}
