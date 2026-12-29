package app.legenda.core.engine.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Content of content/extras/legend.json. */
@Serializable
data class LegendPack(
    val names: List<LegendName>,
    val towns: List<Town>,
    val jobs: List<Job>,
    val islands: List<Island>,
)

@Serializable
data class LegendName(val gender: String, val first: String, val patronymic: String, val surname: String)

@Serializable
data class Town(val ru: String, val prep: String, val gen: String, val en: String)

@Serializable
data class Job(val ru: String, val en: String, val instr: String)

@Serializable
data class Island(
    val id: String,
    val cefr: String,
    val title: String,
    val titleRu: String,
    @SerialName("when") val whenToUse: String,
    val lines: List<Pair2>,
    val slots: List<Slot>,
)

@Serializable
data class Slot(val key: String, val label: String, val options: List<Pair2>)
