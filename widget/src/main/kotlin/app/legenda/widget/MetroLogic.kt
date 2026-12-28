package app.legenda.widget

import app.legenda.core.engine.model.UnitStep

internal enum class StopState { DONE, CURRENT, TODO }

internal object MetroLogic {

    /** One state per station, in the order the steps are done. Steps are done in sequence, so the order alone decides. */
    fun stopStates(current: UnitStep): List<StopState> = UnitStep.entries.map { step ->
        when {
            step.ordinal < current.ordinal -> StopState.DONE
            step == current -> StopState.CURRENT
            else -> StopState.TODO
        }
    }

    fun stepNumber(current: UnitStep): Int = current.ordinal + 1

    val stepCount: Int get() = UnitStep.entries.size
}
