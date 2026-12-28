package app.legenda.feature.home.logic

import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.Stage
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.model.UnitSummary

enum class UnitStatus { FINISHED, CURRENT, OPEN, LOCKED }

enum class StopState { DONE, CURRENT, LOCKED }

data class Stop(val step: UnitStep, val state: StopState)

/** One row of the metro line. [key] is stable and used to remember what is expanded. */
sealed interface LineItem {
    val key: String

    data class StageHeader(val stage: Stage, val locked: Boolean, val opensAfter: String?) : LineItem {
        override val key: String get() = "stage-${stage.number}"
    }

    data class CipherStation(val done: Int, val total: Int, val current: Boolean) : LineItem {
        override val key: String get() = CIPHER_KEY
    }

    data class UnitStation(
        val unit: UnitSummary,
        val stageNumber: Int,
        val status: UnitStatus,
        val stops: List<Stop>,
        val lockedReason: String?,
    ) : LineItem {
        override val key: String get() = unit.id
    }

    data class ExamStation(val stage: Int, val title: String, val current: Boolean) : LineItem {
        override val key: String get() = "exam-$stage"
    }

    companion object {
        const val CIPHER_KEY = "cipher"
    }
}

data class RouteLine(val items: List<LineItem>, val currentKey: String?)

object RouteLineBuilder {
    /**
     * The whole line in course order. The cipher is station zero while groups remain, and is the
     * current station until the first group is done (unless the learner skipped it for now). An
     * exam station ends a stage only while that stage is the newest one open.
     */
    fun build(
        index: CourseIndex,
        unlockedStage: Int,
        stepsDone: Map<String, Set<UnitStep>>,
        cipherDone: Set<String>,
        cipherTotal: Int,
        cipherSkipped: Boolean,
    ): RouteLine {
        val stages = index.stages.sortedBy { it.number }
        val maxStage = stages.maxOfOrNull { it.number } ?: 1
        val unlocked = UnitRules.unlockedIds(index, unlockedStage, stepsDone)
        val currentUnit = stages.asSequence()
            .flatMap { stage -> stage.units.sortedBy { it.order } }
            .firstOrNull { it.id in unlocked && !UnitRules.isFinished(stepsDone[it.id]) }

        val cipherOpen = cipherDone.size < cipherTotal
        val cipherCurrent = cipherOpen && cipherDone.isEmpty() && !cipherSkipped
        val items = mutableListOf<LineItem>()
        if (cipherOpen) {
            items += LineItem.CipherStation(cipherDone.size, cipherTotal, cipherCurrent)
        }

        var examKey: String? = null
        for (stage in stages) {
            val locked = stage.number > unlockedStage
            val previous = stages.firstOrNull { it.number == stage.number - 1 }
            items += LineItem.StageHeader(
                stage = stage,
                locked = locked,
                opensAfter = previous?.takeIf { locked }?.let {
                    "Opens when ${it.title} is finished or its crossing is passed."
                },
            )
            for (unit in stage.units.sortedBy { it.order }) {
                val done = stepsDone[unit.id]
                val status = when {
                    UnitRules.isFinished(done) -> UnitStatus.FINISHED
                    unit.id == currentUnit?.id && !cipherCurrent -> UnitStatus.CURRENT
                    unit.id in unlocked -> UnitStatus.OPEN
                    else -> UnitStatus.LOCKED
                }
                val next = UnitRules.nextStep(done)
                val stops = UnitStep.entries.map { step ->
                    val state = when {
                        done?.contains(step) == true -> StopState.DONE
                        step == next && status != UnitStatus.LOCKED -> StopState.CURRENT
                        else -> StopState.LOCKED
                    }
                    Stop(step, state)
                }
                items += LineItem.UnitStation(
                    unit = unit,
                    stageNumber = stage.number,
                    status = status,
                    stops = stops,
                    lockedReason = UnitRules.lockedReason(unit.id, index, unlockedStage, stepsDone),
                )
            }
            if (stage.number == unlockedStage && stage.number < maxStage) {
                examKey = "exam-${stage.number}"
                items += LineItem.ExamStation(stage.number, stage.title, current = false)
            }
        }

        val currentKey = when {
            cipherCurrent -> LineItem.CIPHER_KEY
            currentUnit != null -> currentUnit.id
            examKey != null -> examKey
            else -> null
        }
        return RouteLine(items = markExam(items, currentKey), currentKey = currentKey)
    }

    private fun markExam(items: List<LineItem>, currentKey: String?): List<LineItem> = items.map { item ->
        if (item is LineItem.ExamStation) item.copy(current = item.key == currentKey) else item
    }
}
