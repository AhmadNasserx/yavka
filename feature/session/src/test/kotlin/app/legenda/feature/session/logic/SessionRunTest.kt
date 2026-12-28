package app.legenda.feature.session.logic

import app.legenda.core.engine.model.CourseUnit
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.session.Exercise
import app.legenda.core.engine.session.SessionBuilder
import app.legenda.core.engine.session.SessionKind
import app.legenda.core.engine.srs.Grade
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class SessionRunTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val unit: CourseUnit = File(System.getProperty("legenda.content") ?: "../../content")
        .resolve("units").listFiles { f -> f.extension == "json" }!!.minBy { it.name }
        .let { json.decodeFromString(it.readText(Charsets.UTF_8)) }

    private fun lesson() = SessionBuilder(Random(1)).lesson(unit, part = 0, speaking = false)

    private fun play(run: SessionRun, wrongFirst: Boolean = false): Int {
        var steps = 0
        val wrongOnce = mutableSetOf<String>()
        while (!run.done) {
            val ex = run.current!!
            if (ex is Exercise.Teach) {
                run.seen()
            } else if (wrongFirst && wrongOnce.add(ex.id)) {
                run.answer(Outcome.WRONG, 1_000)
            } else {
                run.answer(Outcome.RIGHT, 1)
            }
            steps++
            check(steps < 500)
        }
        return steps
    }

    @Test
    fun aPerfectLessonScoresEveryItemOnceAndCountsFastAnswers() {
        val exercises = lesson()
        val run = SessionRun(exercises)
        play(run)
        val scored = exercises.count { it !is Exercise.Teach }
        assertEquals(scored, run.total)
        assertEquals(scored, run.correct)
        assertEquals(scored, run.fastAnswers)
        assertEquals(scored, run.bestCombo)
        assertEquals(1f, run.progress)
    }

    @Test
    fun wrongItemsComeBackAndOnlyTheFirstTryCounts() {
        val exercises = lesson()
        val run = SessionRun(exercises)
        play(run, wrongFirst = true)
        val scored = exercises.count { it !is Exercise.Teach }
        assertEquals(exercises.size + scored, run.size)
        assertEquals(scored, run.total)
        assertEquals(0, run.correct)
        assertTrue(run.wordGrades.values.all { it == Grade.AGAIN })
    }

    @Test
    fun anItemComesBackAtMostTwice() {
        val ex = lesson().first { it !is Exercise.Teach }
        val run = SessionRun(listOf(ex))
        var answers = 0
        while (!run.done) { run.answer(Outcome.WRONG, 0); answers++ }
        assertEquals(1 + SessionRun.MAX_RETURNS, answers)
    }

    @Test
    fun comboMilestonesFallEveryFiveAndAWrongAnswerResetsIt() {
        val scored = lesson().filter { it !is Exercise.Teach }
        val run = SessionRun(scored)
        val milestones = (1..6).map { run.answer(Outcome.RIGHT, 99_999).comboMilestone }
        assertEquals(listOf(false, false, false, false, true, false), milestones)
        run.answer(Outcome.WRONG, 0)
        assertEquals(0, run.combo)
        assertEquals(6, run.bestCombo)
        assertEquals(0, run.fastAnswers)
    }

    @Test
    fun skippedSpeakingNeitherScoresNorCosts() {
        val scored = lesson().filter { it !is Exercise.Teach }.take(2)
        val run = SessionRun(scored)
        run.answer(Outcome.SKIPPED, 0)
        run.answer(Outcome.CLOSE, 0)
        assertEquals(1, run.total)
        assertEquals(1, run.correct)
        assertFalse(run.done && run.size > 2)
    }

    @Test
    fun sourcesAndLessonParts() {
        assertEquals("exam:2", SessionRun.sourceOf(SessionKind.EXAM, null, null, 2))
        assertEquals("lesson:s1u01:lesson_2", SessionRun.sourceOf(SessionKind.LESSON, "s1u01", UnitStep.LESSON_2, null))
        assertEquals("review", SessionRun.sourceOf(SessionKind.REVIEW, null, null, null))
        assertEquals(2, SessionRun.lessonPart(UnitStep.LESSON_3))
        assertEquals(null, SessionRun.lessonPart(UnitStep.DRILL))
        val result = SessionRun(emptyList()).result(SessionKind.QUICK, null, null, null, 10)
        assertEquals(0, result.total)
        assertEquals(SessionKind.QUICK, result.kind)
    }
}
