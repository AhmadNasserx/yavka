package app.legenda.core.engine.model

import kotlinx.serialization.Serializable

/** Generated into content/index.json by tools/build_index.py. */
@Serializable
data class CourseIndex(val stages: List<Stage>, val words: List<Word>)

@Serializable
data class Stage(
    val number: Int,
    val title: String,
    val titleRu: String,
    val cefr: String,
    val ilr: String,
    val units: List<UnitSummary>,
)

@Serializable
data class UnitSummary(
    val id: String,
    val stage: Int,
    val order: Int,
    val title: String,
    val titleRu: String,
    val goal: String,
)
