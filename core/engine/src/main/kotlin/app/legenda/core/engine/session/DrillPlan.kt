package app.legenda.core.engine.session

import app.legenda.core.engine.model.CourseUnit
import app.legenda.core.engine.model.Drill
import app.legenda.core.engine.model.DrillItem
import kotlin.random.Random

/** Twelve cards from both drills in turn, with the time limit falling from 9 to 5 seconds. */
internal class DrillPlan(random: Random) {
    private val items = Items(random)
    private val choices = Choices(random)

    fun build(unit: CourseUnit): List<Exercise> {
        val cards = dealt(unit.drills).take(CARDS)
        val count = cards.size
        return cards.mapIndexedNotNull { index, (drill, item) ->
            val options = choices.forTexts(item.answer, item.distractors) ?: return@mapIndexedNotNull null
            val limit = if (count <= 1) MAX_LIMIT_MS else MAX_LIMIT_MS - (MAX_LIMIT_MS - MIN_LIMIT_MS) * index / (count - 1)
            items.drillCard(
                id = "${unit.id}:drill:$index",
                instruction = drill.instruction,
                model = drill.model,
                cue = item.cue,
                options = options,
                limitMs = limit,
            )
        }
    }

    private fun dealt(drills: List<Drill>): List<Pair<Drill, DrillItem>> {
        val rounds = drills.maxOfOrNull { it.items.size } ?: 0
        return (0 until rounds).flatMap { round ->
            drills.mapNotNull { drill -> drill.items.getOrNull(round)?.let { drill to it } }
        }
    }

    private companion object {
        const val CARDS = 12
        const val MAX_LIMIT_MS = 9_000L
        const val MIN_LIMIT_MS = 5_000L
    }
}
