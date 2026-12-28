package app.legenda.widget

import app.legenda.core.engine.model.UnitStep
import org.junit.Assert.assertEquals
import org.junit.Test

class MetroLogicTest {

    @Test
    fun stopsBeforeTheCurrentAreDoneAndTheRestAreTodo() {
        assertEquals(
            listOf(
                StopState.DONE,
                StopState.DONE,
                StopState.DONE,
                StopState.CURRENT,
                StopState.TODO,
                StopState.TODO,
            ),
            MetroLogic.stopStates(UnitStep.DRILL),
        )
    }

    @Test
    fun firstStepHasNoDoneStops() {
        val states = MetroLogic.stopStates(UnitStep.LESSON_1)
        assertEquals(StopState.CURRENT, states.first())
        assertEquals(5, states.count { it == StopState.TODO })
    }

    @Test
    fun stepNumbersRunFromOneToSix() {
        assertEquals(1, MetroLogic.stepNumber(UnitStep.LESSON_1))
        assertEquals(4, MetroLogic.stepNumber(UnitStep.DRILL))
        assertEquals(6, MetroLogic.stepNumber(UnitStep.OPERATION))
        assertEquals(6, MetroLogic.stepCount)
    }
}
