package app.legenda.feature.home.logic

import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.SessionKind
import app.legenda.core.engine.srs.MemoryState

/** Where a station stands on the metro line. */
enum class StationState { DONE, CURRENT, OPEN, LOCKED }

/** Words in the Archive by how well they are held. */
enum class Strength { FADING, WEAK, STEADY, SOLID }

object RouteLogic {
    private const val WEAK_DAYS = 3.0
    private const val STEADY_DAYS = 10.0
    private const val SOLID_DAYS = 21.0

    /** The screen that runs [step] of [unitId]. */
    fun routeFor(unitId: String, step: UnitStep): Route = when (step) {
        UnitStep.LESSON_1, UnitStep.LESSON_2, UnitStep.LESSON_3 -> Route.Session(SessionKind.LESSON, unitId, step)
        UnitStep.DRILL -> Route.Session(SessionKind.DRILL, unitId, step)
        UnitStep.INTERCEPT -> Route.Intercept(unitId)
        UnitStep.OPERATION -> Route.Operation(unitId)
    }

    /** The first step of a unit not done yet, or null when all six are done. */
    fun nextStep(done: Set<UnitStep>): UnitStep? = UnitStep.entries.firstOrNull { it !in done }

    fun stationState(unitId: String, stage: Int, unlockedStage: Int, currentUnitId: String, done: Set<UnitStep>): StationState = when {
        done.containsAll(UnitStep.entries) -> StationState.DONE
        unitId == currentUnitId -> StationState.CURRENT
        stage > unlockedStage -> StationState.LOCKED
        done.isNotEmpty() -> StationState.OPEN
        else -> StationState.LOCKED
    }

    /** Due words count as fading whatever their stability; otherwise stability in days sets the mark. */
    fun strength(state: MemoryState, now: Long): Strength = when {
        state.due <= now -> Strength.FADING
        state.stability < WEAK_DAYS -> Strength.WEAK
        state.stability < STEADY_DAYS -> Strength.STEADY
        state.stability >= SOLID_DAYS -> Strength.SOLID
        else -> Strength.STEADY
    }

    /** "Working through A2, ILR 1+" from the stage the learner is in. */
    fun levelLine(cefr: String, ilr: String): String = "Working through $cefr, ILR $ilr"
}
