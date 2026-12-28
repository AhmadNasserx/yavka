package app.legenda.feature.home.logic

import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.SessionKind
import app.legenda.core.engine.srs.MemoryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RouteLogicTest {
    @Test
    fun everyStepOpensItsScreen() {
        assertEquals(Route.Session(SessionKind.LESSON, "s1u01", UnitStep.LESSON_2), RouteLogic.routeFor("s1u01", UnitStep.LESSON_2))
        assertEquals(Route.Session(SessionKind.DRILL, "s1u01", UnitStep.DRILL), RouteLogic.routeFor("s1u01", UnitStep.DRILL))
        assertEquals(Route.Intercept("s1u01"), RouteLogic.routeFor("s1u01", UnitStep.INTERCEPT))
        assertEquals(Route.Operation("s1u01"), RouteLogic.routeFor("s1u01", UnitStep.OPERATION))
    }

    @Test
    fun theNextStepIsTheFirstNotDone() {
        assertEquals(UnitStep.LESSON_1, RouteLogic.nextStep(emptySet()))
        assertEquals(UnitStep.DRILL, RouteLogic.nextStep(setOf(UnitStep.LESSON_1, UnitStep.LESSON_2, UnitStep.LESSON_3)))
        assertNull(RouteLogic.nextStep(UnitStep.entries.toSet()))
    }

    @Test
    fun stationStates() {
        val all = UnitStep.entries.toSet()
        assertEquals(StationState.DONE, RouteLogic.stationState("a", 1, 1, "a", all))
        assertEquals(StationState.CURRENT, RouteLogic.stationState("a", 1, 1, "a", emptySet()))
        assertEquals(StationState.OPEN, RouteLogic.stationState("b", 1, 1, "a", setOf(UnitStep.LESSON_1)))
        assertEquals(StationState.LOCKED, RouteLogic.stationState("c", 1, 1, "a", emptySet()))
        assertEquals(StationState.LOCKED, RouteLogic.stationState("d", 3, 2, "a", setOf(UnitStep.LESSON_1)))
    }

    @Test
    fun strengthFollowsDueAndStability() {
        fun state(stability: Double, due: Long) = MemoryState(stability, 5.0, 1, 0, 0, due)
        assertEquals(Strength.FADING, RouteLogic.strength(state(50.0, 10), now = 10))
        assertEquals(Strength.WEAK, RouteLogic.strength(state(1.0, 100), now = 10))
        assertEquals(Strength.STEADY, RouteLogic.strength(state(12.0, 100), now = 10))
        assertEquals(Strength.SOLID, RouteLogic.strength(state(30.0, 100), now = 10))
    }
}
