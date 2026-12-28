package app.legenda.feature.session

import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.Stage
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.model.UnitSummary
import app.legenda.core.engine.model.Word
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.session.SessionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SessionHelpersTest {

    private fun unit(id: String, stage: Int, order: Int) =
        UnitSummary(id, stage, order, "t", "т", "g")

    private val index = CourseIndex(
        stages = listOf(
            Stage(1, "A", "А", "A1", "0", listOf(unit("s1u01", 1, 1), unit("s1u02", 1, 2))),
            Stage(2, "B", "Б", "A2", "1", listOf(unit("s2u01", 2, 1))),
        ),
        words = listOf(
            Word("s1u01w01", "да", "yes", "particle"),
            Word("s1u02w01", "нет", "no", "particle"),
            Word("s2u01w01", "кот", "cat", "noun", gender = "m"),
        ),
    )

    @Test
    fun secondUnitOpensOnlyAfterTheFirstIsFinished() {
        val locked = SessionPool.unlockedUnitIds(index, unlockedStage = 2, stepsDone = emptyMap())
        assertEquals(setOf("s1u01", "s2u01"), locked)
        val open = SessionPool.unlockedUnitIds(index, 2, mapOf("s1u01" to UnitStep.entries.toSet()))
        assertEquals(setOf("s1u01", "s1u02", "s2u01"), open)
    }

    @Test
    fun poolWordsFollowTheUnlockedUnits() {
        val words = SessionPool.poolWords(index, setOf("s1u01"))
        assertEquals(listOf("s1u01w01"), words.map { it.id })
    }

    @Test
    fun finishedUnitsNeedEverySecondStep() {
        val partial = mapOf("s1u01" to setOf(UnitStep.LESSON_1, UnitStep.DRILL))
        assertEquals(emptyList<String>(), SessionPool.finishedUnitIds(partial))
        val full = mapOf("s1u01" to UnitStep.entries.toSet())
        assertEquals(listOf("s1u01"), SessionPool.finishedUnitIds(full))
    }

    @Test
    fun praiseNeverRepeatsTheLastLine() {
        val random = Random(7)
        var previous: Int? = null
        repeat(200) {
            val next = Praises.pick(random, previous)
            assertNotEquals(previous, next)
            previous = next
        }
    }

    @Test
    fun praiseAlwaysHasARussianAndAnEnglishLine() {
        assertTrue(Praises.all.all { it.ru.isNotBlank() && it.en.isNotBlank() })
    }

    @Test
    fun examPassesAtEightyPercentAndOnlyForExams() {
        fun result(kind: SessionKind, correct: Int, total: Int) =
            SessionResult(kind, "exam:1", null, null, correct, total, 0, 0, 0, 0, 0L)
        assertEquals(false, examPassed(result(SessionKind.EXAM, 19, 24)))
        assertEquals(true, examPassed(result(SessionKind.EXAM, 20, 24)))
        assertEquals(true, examPassed(result(SessionKind.EXAM, 4, 5)))
        assertEquals(false, examPassed(result(SessionKind.EXAM, 3, 5)))
        assertNull(examPassed(result(SessionKind.LESSON, 24, 24)))
    }

    @Test
    fun typingHintKeepsRightLettersAndRevealsOneMore() {
        assertEquals("п", TypeHint.reveal("", "привет"))
        assertEquals("при", TypeHint.reveal("пр", "привет"))
        assertEquals("привет", TypeHint.reveal("приве", "привет"))
    }

    @Test
    fun typingHintFixesAWrongLetterAndIgnoresStressAndYo() {
        assertEquals("пр", TypeHint.reveal("пл", "при́вет"))
        assertEquals("е", TypeHint.reveal("", "её"))
        assertEquals("ел", TypeHint.reveal("е", "ел"))
    }
}
