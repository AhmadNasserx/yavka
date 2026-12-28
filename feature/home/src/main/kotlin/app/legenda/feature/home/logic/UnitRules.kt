package app.legenda.feature.home.logic

import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.Stage
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.model.UnitSummary

/**
 * Unlocking as the course applies it. The same rule lives in :core:data, which keeps it internal,
 * so the home screens compute it from the index and the finished steps.
 */
object UnitRules {
    fun isFinished(done: Set<UnitStep>?): Boolean = done != null && done.containsAll(UnitStep.entries)

    fun nextStep(done: Set<UnitStep>?): UnitStep? = UnitStep.entries.firstOrNull { done == null || it !in done }

    /** A stage opens its first unit, and each unit after a finished one. */
    fun unlockedIds(index: CourseIndex, unlockedStage: Int, stepsDone: Map<String, Set<UnitStep>>): Set<String> =
        buildSet {
            for (stage in index.stages.sortedBy { it.number }) {
                if (stage.number > unlockedStage) break
                for (unit in stage.units.sortedBy { it.order }) {
                    add(unit.id)
                    if (!isFinished(stepsDone[unit.id])) break
                }
            }
        }

    fun stageOf(index: CourseIndex, unitId: String): Stage? =
        index.stages.firstOrNull { stage -> stage.units.any { it.id == unitId } }

    /** Null when the unit is open. Otherwise the sentence that says what earns it. */
    fun lockedReason(
        unitId: String,
        index: CourseIndex,
        unlockedStage: Int,
        stepsDone: Map<String, Set<UnitStep>>,
    ): String? {
        val stage = stageOf(index, unitId) ?: return null
        val unit = stage.units.first { it.id == unitId }
        if (stage.number > unlockedStage) {
            val previous = index.stages.firstOrNull { it.number == stage.number - 1 }
            return if (previous == null) {
                "This stage is not open yet."
            } else {
                "Finish ${previous.title} or pass its crossing to open ${stage.title}."
            }
        }
        val blocker = stage.units
            .filter { it.order < unit.order }
            .sortedBy { it.order }
            .firstOrNull { !isFinished(stepsDone[it.id]) }
            ?: return null
        return "Finish ${blocker.title} to earn this label."
    }

    fun previousUnit(stage: Stage, unit: UnitSummary): UnitSummary? =
        stage.units.filter { it.order < unit.order }.maxByOrNull { it.order }
}
