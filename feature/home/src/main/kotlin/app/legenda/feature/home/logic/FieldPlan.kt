package app.legenda.feature.home.logic

import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.UnitStep

enum class FieldPanel { NUMBERS, TRAY, SHADOW, DRILLS, LISTENING, LEGEND, CIPHER }

data class FieldFacts(
    val cipherDone: Int,
    val learned: Int,
    val dueCount: Int,
    val stationBest: Int,
    val drillUnitId: String?,
    val drillUnitTitle: String?,
)

data class FieldRecommendation(val panel: FieldPanel, val reason: String)

object FieldPlan {
    const val LISTEN_WHEN_DUE = 5

    fun recommend(facts: FieldFacts): FieldRecommendation = when {
        facts.cipherDone == 0 -> FieldRecommendation(
            FieldPanel.CIPHER,
            "The alphabet comes first. Six short groups, and every word after them reads easier.",
        )
        facts.learned == 0 -> FieldRecommendation(
            FieldPanel.NUMBERS,
            "Numbers need no words yet. One round sets a first score.",
        )
        facts.dueCount >= LISTEN_WHEN_DUE -> FieldRecommendation(
            FieldPanel.LISTENING,
            "${facts.dueCount} words are fading. Hearing them is a quick way to keep them.",
        )
        facts.stationBest == 0 -> FieldRecommendation(
            FieldPanel.NUMBERS,
            "No numbers score yet. One round is enough to start.",
        )
        facts.drillUnitId != null -> FieldRecommendation(
            FieldPanel.DRILLS,
            "The drill for ${facts.drillUnitTitle ?: "your latest unit"} is done. Speed is what is left to build.",
        )
        else -> FieldRecommendation(
            FieldPanel.SHADOW,
            "Repeat a finished sentence along with the recording. It trains the mouth as well as the ear.",
        )
    }

    /** Null when the panel opens, otherwise the reason it is shut. */
    fun closedReason(panel: FieldPanel, facts: FieldFacts): String? = when (panel) {
        FieldPanel.DRILLS -> if (facts.drillUnitId == null) {
            "Opens when a unit's drill is done. The lessons of the first unit come first."
        } else {
            null
        }
        FieldPanel.SHADOW, FieldPanel.LISTENING -> if (facts.learned == 0) {
            "Opens after your first lesson."
        } else {
            null
        }
        FieldPanel.NUMBERS, FieldPanel.TRAY, FieldPanel.LEGEND, FieldPanel.CIPHER -> null
    }

    /** The latest unit, in course order, whose drill is done. */
    fun latestDrillUnit(index: CourseIndex, stepsDone: Map<String, Set<UnitStep>>): Pair<String, String>? {
        val units = index.stages.sortedBy { it.number }.flatMap { stage -> stage.units.sortedBy { it.order } }
        val unit = units.lastOrNull { stepsDone[it.id]?.contains(UnitStep.DRILL) == true } ?: return null
        return unit.id to unit.title
    }
}
