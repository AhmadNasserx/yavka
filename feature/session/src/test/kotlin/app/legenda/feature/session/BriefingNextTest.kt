package app.legenda.feature.session

import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.SessionKind
import org.junit.Assert.assertEquals
import org.junit.Test

class BriefingNextTest {

    @Test
    fun aNewUnitStartsWithLessonOne() {
        val action = BriefingNext.of("s1u06", emptySet())
        assertEquals("Start lesson 1", action.label)
        assertEquals(Route.Session(SessionKind.LESSON, "s1u06", UnitStep.LESSON_1), action.route)
    }

    @Test
    fun theLabelFollowsTheFirstUnfinishedStep() {
        val action = BriefingNext.of("s1u06", setOf(UnitStep.LESSON_1, UnitStep.LESSON_2, UnitStep.LESSON_3))
        assertEquals("Continue: Drill", action.label)
        assertEquals(Route.Session(SessionKind.DRILL, "s1u06", UnitStep.DRILL), action.route)
    }

    @Test
    fun interceptAndOperationOpenTheirOwnScreens() {
        assertEquals(Route.Intercept("s1u06"), BriefingNext.routeFor("s1u06", UnitStep.INTERCEPT))
        assertEquals(Route.Operation("s1u06"), BriefingNext.routeFor("s1u06", UnitStep.OPERATION))
        assertEquals("Continue: Operation", BriefingNext.of("s1u06", UnitStep.entries.toSet() - UnitStep.OPERATION).label)
    }

    @Test
    fun aFinishedUnitOffersReplay() {
        val action = BriefingNext.of("s1u06", UnitStep.entries.toSet())
        assertEquals("Replay lesson 1", action.label)
    }
}
