package app.legenda.feature.home.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FieldPlanTest {
    private fun facts(
        cipher: Int = 6,
        learned: Int = 20,
        due: Int = 0,
        best: Int = 10,
        drill: String? = null,
    ) = FieldFacts(cipher, learned, due, best, drill, drill?.let { "Unit title" })

    @Test
    fun cipherComesFirstForNewLearners() {
        assertEquals(FieldPanel.CIPHER, FieldPlan.recommend(facts(cipher = 0, learned = 0)).panel)
    }

    @Test
    fun numbersWhenNothingIsLearnedYet() {
        assertEquals(FieldPanel.NUMBERS, FieldPlan.recommend(facts(learned = 0)).panel)
    }

    @Test
    fun listeningWhenReviewsPile() {
        val rec = FieldPlan.recommend(facts(due = 7))
        assertEquals(FieldPanel.LISTENING, rec.panel)
        assertEquals("7 words are fading. Hearing them is a quick way to keep them.", rec.reason)
    }

    @Test
    fun numbersWhenNoScoreYet() {
        assertEquals(FieldPanel.NUMBERS, FieldPlan.recommend(facts(best = 0)).panel)
    }

    @Test
    fun drillsWhenADrillIsDone() {
        val rec = FieldPlan.recommend(facts(drill = "s1u02"))
        assertEquals(FieldPanel.DRILLS, rec.panel)
        assertEquals("The drill for Unit title is done. Speed is what is left to build.", rec.reason)
    }

    @Test
    fun shadowingIsTheDefault() {
        assertEquals(FieldPanel.SHADOW, FieldPlan.recommend(facts()).panel)
    }

    @Test
    fun drillsCloseUntilADrillIsDone() {
        assertNotNull(FieldPlan.closedReason(FieldPanel.DRILLS, facts()))
        assertNull(FieldPlan.closedReason(FieldPanel.DRILLS, facts(drill = "s1u01")))
    }

    @Test
    fun listeningAndShadowingNeedAWord() {
        assertNotNull(FieldPlan.closedReason(FieldPanel.LISTENING, facts(learned = 0)))
        assertNotNull(FieldPlan.closedReason(FieldPanel.SHADOW, facts(learned = 0)))
        assertNull(FieldPlan.closedReason(FieldPanel.LEGEND, facts(learned = 0)))
    }

    @Test
    fun latestDrillUnitIsTheLastInCourseOrder() {
        val done = mapOf(
            "s1u01" to setOf(app.legenda.core.engine.model.UnitStep.DRILL),
            "s1u02" to setOf(app.legenda.core.engine.model.UnitStep.LESSON_1),
        )
        assertEquals("s1u01" to "Unit 1.1", FieldPlan.latestDrillUnit(fixtureIndex, done))
        assertNull(FieldPlan.latestDrillUnit(fixtureIndex, emptyMap()))
    }
}
