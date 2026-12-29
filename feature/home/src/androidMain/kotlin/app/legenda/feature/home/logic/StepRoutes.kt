package app.legenda.feature.home.logic

import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.SessionKind

/** Where a unit step is played. */
fun routeFor(unitId: String, step: UnitStep): Route = when (step) {
    UnitStep.LESSON_1, UnitStep.LESSON_2, UnitStep.LESSON_3 ->
        Route.Session(kind = SessionKind.LESSON, unitId = unitId, step = step)
    UnitStep.DRILL -> Route.Session(kind = SessionKind.DRILL, unitId = unitId, step = step)
    UnitStep.INTERCEPT -> Route.Intercept(unitId)
    UnitStep.OPERATION -> Route.Operation(unitId)
}
