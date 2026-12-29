package app.legenda.core.engine.model

import kotlinx.serialization.Serializable

/** Steps of one unit, done in this order. The briefing opens before LESSON_1 and stays readable. */
@Serializable
enum class UnitStep { LESSON_1, LESSON_2, LESSON_3, DRILL, INTERCEPT, OPERATION }
