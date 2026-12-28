package app.legenda.core.engine.model

import kotlinx.serialization.Serializable

/** Content of content/extras/methods.json: {"cards": [...]}. */
@Serializable
data class MethodPack(val cards: List<MethodCard>)

@Serializable
data class MethodCard(
    val id: String,
    val title: String,
    val claim: String,
    val inApp: String,
    val source: String,
    val url: String,
)
