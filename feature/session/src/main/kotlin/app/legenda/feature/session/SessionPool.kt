package app.legenda.feature.session

import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.model.Word

/** Which units and words a practice session may draw on. Same rules as the route map. */
internal object SessionPool {

    fun isFinished(steps: Set<UnitStep>?): Boolean = steps != null && steps.containsAll(UnitStep.entries)

    /** Stages up to [unlockedStage]; inside a stage each unit opens after the one before it is finished. */
    fun unlockedUnitIds(
        index: CourseIndex,
        unlockedStage: Int,
        stepsDone: Map<String, Set<UnitStep>>,
    ): Set<String> {
        val ids = mutableSetOf<String>()
        for (stage in index.stages.sortedBy { it.number }) {
            if (stage.number > unlockedStage) break
            for (unit in stage.units.sortedBy { it.order }) {
                ids += unit.id
                if (!isFinished(stepsDone[unit.id])) break
            }
        }
        return ids
    }

    fun finishedUnitIds(stepsDone: Map<String, Set<UnitStep>>): List<String> =
        stepsDone.filterValues { isFinished(it) }.keys.toList()

    fun poolWords(index: CourseIndex, unlockedUnitIds: Set<String>): List<Word> =
        index.words.filter { it.unitId in unlockedUnitIds }
}
