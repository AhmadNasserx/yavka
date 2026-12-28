package app.legenda.core.engine.progress

import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.session.SessionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class XpRulesTest {

    private fun result(
        correct: Int,
        total: Int,
        bestCombo: Int = 0,
        step: UnitStep? = null,
    ) = SessionResult(
        kind = SessionKind.LESSON,
        source = "lesson",
        unitId = "s1u01",
        step = step,
        correct = correct,
        total = total,
        fastAnswers = 0,
        bestCombo = bestCombo,
        spoken = 0,
        listened = 0,
        durationMs = 60_000L,
    )

    @Test
    fun noXpWithoutAttemptsOrWithoutAnyCorrectAnswer() {
        assertEquals(0, XpRules.xp(result(correct = 0, total = 0, step = UnitStep.LESSON_1)))
        assertEquals(0, XpRules.xp(result(correct = 0, total = 10, bestCombo = 9, step = UnitStep.LESSON_1)))
    }

    @Test
    fun ordinaryLessonPartIsWorthCorrectAnswersPlusComboAndStep() {
        assertEquals(18 + 2 + 8, XpRules.xp(result(correct = 18, total = 22, bestCombo = 7, step = UnitStep.LESSON_1)))
        assertEquals(18 + 2, XpRules.xp(result(correct = 18, total = 22, bestCombo = 7)))
    }

    @Test
    fun comboBonusGrowsEveryFiveAndStopsAtFifteen() {
        assertEquals(10, XpRules.xp(result(correct = 10, total = 20, bestCombo = 4)))
        assertEquals(12, XpRules.xp(result(correct = 10, total = 20, bestCombo = 5)))
        assertEquals(16, XpRules.xp(result(correct = 10, total = 20, bestCombo = 15)))
        assertEquals(16, XpRules.xp(result(correct = 10, total = 20, bestCombo = 40)))
    }

    @Test
    fun perfectSessionAddsABonus() {
        assertEquals(12 + 6 + 5, XpRules.xp(result(correct = 12, total = 12, bestCombo = 15)))
        assertEquals(11 + 6, XpRules.xp(result(correct = 11, total = 12, bestCombo = 15)))
    }

    @Test
    fun resultIsNeverAboveSixty() {
        assertEquals(60, XpRules.xp(result(correct = 60, total = 60, bestCombo = 15, step = UnitStep.OPERATION)))
    }

    @Test
    fun ordinarySessionsStayRoughlyBetweenFifteenAndForty() {
        for (total in 12..24) {
            for (correct in 0..total) {
                for (combo in listOf(0, 5, 10, 15)) {
                    val xp = XpRules.xp(result(correct, total, combo, step = UnitStep.LESSON_2))
                    assertTrue("xp $xp for $correct of $total combo $combo", xp in 0..60)
                    if (correct * 10 >= total * 7) {
                        assertTrue("xp $xp for $correct of $total", xp >= 15)
                        assertTrue("xp $xp for $correct of $total", xp <= 45)
                    }
                }
            }
        }
    }
}
