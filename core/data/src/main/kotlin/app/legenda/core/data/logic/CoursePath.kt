package app.legenda.core.data.logic

import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.Stage
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.model.UnitSummary

/** Unlocking and the current step, computed from the course index and the finished steps. */
internal object CoursePath {

    fun isFinished(done: Set<UnitStep>?): Boolean = done != null && done.containsAll(UnitStep.entries)

    fun maxStage(index: CourseIndex): Int = index.stages.maxOfOrNull { it.number } ?: 1

    fun stageOfUnit(index: CourseIndex, unitId: String): Stage? =
        index.stages.firstOrNull { stage -> stage.units.any { it.id == unitId } }

    fun stageComplete(stage: Stage, stepsDone: Map<String, Set<UnitStep>>): Boolean =
        stage.units.isNotEmpty() && stage.units.all { isFinished(stepsDone[it.id]) }

    /**
     * A unit is unlocked when its stage is at most [unlockedStage] and every earlier unit of
     * its stage is finished. The first unit of a stage is always unlocked.
     */
    fun unlockedUnits(
        index: CourseIndex,
        unlockedStage: Int,
        stepsDone: Map<String, Set<UnitStep>>,
    ): List<UnitSummary> {
        val unlocked = mutableListOf<UnitSummary>()
        for (stage in index.stages.sortedBy { it.number }) {
            if (stage.number > unlockedStage) break
            for (unit in stage.units.sortedBy { it.order }) {
                unlocked += unit
                if (!isFinished(stepsDone[unit.id])) break
            }
        }
        return unlocked
    }

    /**
     * The first unlocked unit with an unfinished step, and that step. When every unlocked unit
     * is finished, the last unlocked unit with its OPERATION step.
     */
    fun current(
        index: CourseIndex,
        unlockedStage: Int,
        stepsDone: Map<String, Set<UnitStep>>,
    ): Pair<String, UnitStep> {
        val units = unlockedUnits(index, unlockedStage, stepsDone)
        for (unit in units) {
            val done = stepsDone[unit.id].orEmpty()
            val next = UnitStep.entries.firstOrNull { it !in done }
            if (next != null) return unit.id to next
        }
        val last = units.lastOrNull() ?: return "" to UnitStep.LESSON_1
        return last.id to UnitStep.OPERATION
    }
}
