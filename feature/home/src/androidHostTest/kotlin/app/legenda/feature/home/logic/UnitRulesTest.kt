package app.legenda.feature.home.logic

import app.legenda.core.engine.model.UnitStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UnitRulesTest {
    @Test
    fun firstUnitOfEachOpenStageIsUnlocked() {
        val ids = UnitRules.unlockedIds(fixtureIndex, unlockedStage = 1, stepsDone = emptyMap())
        assertEquals(setOf("s1u01"), ids)
    }

    @Test
    fun unitsOpenInOrderAfterEachFinishedUnit() {
        val done = mapOf("s1u01" to all())
        val ids = UnitRules.unlockedIds(fixtureIndex, unlockedStage = 1, stepsDone = done)
        assertEquals(setOf("s1u01", "s1u02"), ids)
    }

    @Test
    fun stageBeyondUnlockedStageStaysShut() {
        val ids = UnitRules.unlockedIds(fixtureIndex, unlockedStage = 2, stepsDone = emptyMap())
        assertTrue("s2u01" in ids)
        assertTrue("s3u01" !in ids)
    }

    @Test
    fun lockedStageNamesThePreviousStage() {
        val reason = UnitRules.lockedReason("s2u01", fixtureIndex, unlockedStage = 1, stepsDone = emptyMap())
        assertEquals("Finish Arrival or pass its crossing to open Cover.", reason)
    }

    @Test
    fun lockedUnitNamesTheBlockingUnit() {
        val reason = UnitRules.lockedReason("s1u03", fixtureIndex, unlockedStage = 1, stepsDone = emptyMap())
        assertEquals("Finish Unit 1.1 to earn this label.", reason)
    }

    @Test
    fun openUnitHasNoReason() {
        assertNull(UnitRules.lockedReason("s1u01", fixtureIndex, 1, emptyMap()))
    }

    @Test
    fun nextStepFollowsTheOrderOfSteps() {
        assertEquals(UnitStep.LESSON_1, UnitRules.nextStep(null))
        assertEquals(UnitStep.DRILL, UnitRules.nextStep(setOf(UnitStep.LESSON_1, UnitStep.LESSON_2, UnitStep.LESSON_3)))
        assertNull(UnitRules.nextStep(all()))
    }

    @Test
    fun routesFollowTheStep() {
        assertEquals(
            app.legenda.core.engine.nav.Route.Session(
                app.legenda.core.engine.session.SessionKind.LESSON, "s1u01", UnitStep.LESSON_2,
            ),
            routeFor("s1u01", UnitStep.LESSON_2),
        )
        assertEquals(app.legenda.core.engine.nav.Route.Intercept("s1u01"), routeFor("s1u01", UnitStep.INTERCEPT))
        assertEquals(app.legenda.core.engine.nav.Route.Operation("s1u01"), routeFor("s1u01", UnitStep.OPERATION))
    }
}
