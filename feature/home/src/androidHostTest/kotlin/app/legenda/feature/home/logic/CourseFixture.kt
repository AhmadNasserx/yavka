package app.legenda.feature.home.logic

import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.Stage
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.model.UnitSummary

internal fun unit(stage: Int, order: Int): UnitSummary = UnitSummary(
    id = "s${stage}u%02d".format(order),
    stage = stage,
    order = order,
    title = "Unit $stage.$order",
    titleRu = "Юнит $stage.$order",
    goal = "Goal $stage.$order",
)

/** Two stages: stage 1 with three units, stage 2 with two units, stage 3 with one unit. */
internal val fixtureIndex: CourseIndex = CourseIndex(
    stages = listOf(
        Stage(1, "Arrival", "Прибытие", "A1", "0+ to 1", listOf(unit(1, 1), unit(1, 2), unit(1, 3))),
        Stage(2, "Cover", "Легенда", "A2", "1+", listOf(unit(2, 1), unit(2, 2))),
        Stage(3, "Contact", "Контакт", "B1", "2", listOf(unit(3, 1))),
    ),
    words = emptyList(),
)

internal fun all(): Set<UnitStep> = UnitStep.entries.toSet()
