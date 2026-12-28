package app.legenda.feature.session

import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.SessionKind

/** The button at the foot of the briefing: what it says and where it goes. */
internal data class NextAction(val label: String, val route: Route)

/** The next unfinished step of a unit, in the order the steps are done. */
internal object BriefingNext {

    fun of(unitId: String, done: Set<UnitStep>): NextAction {
        val next = UnitStep.entries.firstOrNull { it !in done }
            ?: return NextAction("Replay lesson 1", routeFor(unitId, UnitStep.LESSON_1))
        val label = if (done.isEmpty() && next == UnitStep.LESSON_1) {
            "Start lesson 1"
        } else {
            "Continue: ${stepLabel(next)}"
        }
        return NextAction(label, routeFor(unitId, next))
    }

    fun stepLabel(step: UnitStep): String = when (step) {
        UnitStep.LESSON_1 -> "Lesson 1"
        UnitStep.LESSON_2 -> "Lesson 2"
        UnitStep.LESSON_3 -> "Lesson 3"
        UnitStep.DRILL -> "Drill"
        UnitStep.INTERCEPT -> "Intercept"
        UnitStep.OPERATION -> "Operation"
    }

    fun routeFor(unitId: String, step: UnitStep): Route = when (step) {
        UnitStep.LESSON_1, UnitStep.LESSON_2, UnitStep.LESSON_3 -> Route.Session(SessionKind.LESSON, unitId, step)
        UnitStep.DRILL -> Route.Session(SessionKind.DRILL, unitId, step)
        UnitStep.INTERCEPT -> Route.Intercept(unitId)
        UnitStep.OPERATION -> Route.Operation(unitId)
    }
}
