package app.legenda.core.engine.model

import kotlinx.serialization.Serializable

@Serializable
data class CourseUnit(
    val id: String,
    val stage: Int,
    val order: Int,
    val title: String,
    val titleRu: String,
    val goal: String,
    val briefing: Briefing,
    val words: List<Word>,
    val sentences: List<Sentence>,
    val drills: List<Drill>,
    val intercept: Intercept,
    val operation: Operation,
)

@Serializable
data class Briefing(val title: String, val blocks: List<Block>)

@Serializable
data class Block(
    val kind: String,
    val text: String? = null,
    val ru: String? = null,
    val en: String? = null,
    val rows: List<List<String>>? = null,
)

@Serializable
data class Word(
    val id: String,
    val ru: String,
    val en: String,
    val pos: String,
    val hint: String? = null,
    val gender: String? = null,
    val pair: String? = null,
) {
    val unitId: String get() = id.take(5)
}

@Serializable
data class Sentence(
    val id: String,
    val ru: String,
    val en: String,
    val focus: String,
    val distractors: List<String>,
)

@Serializable
data class Drill(
    val id: String,
    val kind: String,
    val instruction: String,
    val model: DrillModel,
    val items: List<DrillItem>,
)

@Serializable
data class DrillModel(val cue: String, val answer: String)

@Serializable
data class DrillItem(val cue: String, val answer: String, val distractors: List<String>)

@Serializable
data class Intercept(
    val id: String,
    val title: String,
    val setting: String,
    val lines: List<Line>,
    val questions: List<Question>,
)

@Serializable
data class Line(val speaker: String, val ru: String, val en: String)

@Serializable
data class Question(val q: String, val choices: List<String>, val answer: Int)

@Serializable
data class Operation(
    val id: String,
    val title: String,
    val setting: String,
    val brief: String,
    val npc: Npc,
    val start: String,
    val nodes: List<Node>,
)

@Serializable
data class Npc(val name: String, val role: String)

@Serializable
data class Node(val id: String, val ru: String, val en: String, val replies: List<Reply>)

@Serializable
data class Reply(
    val ru: String,
    val en: String,
    val quality: String,
    val feedback: String,
    val next: String,
)
