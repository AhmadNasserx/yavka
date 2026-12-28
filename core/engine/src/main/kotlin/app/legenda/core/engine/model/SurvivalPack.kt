package app.legenda.core.engine.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Content of content/extras/survival.json. */
@Serializable
data class SurvivalPack(val phrases: List<Survival>)

@Serializable
data class Survival(
    val ru: String,
    val en: String,
    @SerialName("when") val whenToUse: String,
)
