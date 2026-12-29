package app.legenda.core.engine.session

import app.legenda.core.engine.model.DrillModel
import app.legenda.core.engine.model.Sentence
import app.legenda.core.engine.model.Word

sealed interface Exercise {
    val id: String
    val wordId: String?
    val expectedMs: Long

    /** Shows a new word with its meaning and, optionally, an example sentence. */
    data class Teach(
        override val id: String,
        override val wordId: String?,
        override val expectedMs: Long,
        val word: Word,
        val example: Sentence?,
    ) : Exercise

    /** Russian shown and spoken, pick the English meaning. */
    data class PickMeaning(
        override val id: String,
        override val wordId: String?,
        override val expectedMs: Long,
        val word: Word,
        val choices: List<String>,
        val answer: Int,
    ) : Exercise

    /** English shown, pick the Russian word. */
    data class PickRussian(
        override val id: String,
        override val wordId: String?,
        override val expectedMs: Long,
        val word: Word,
        val choices: List<String>,
        val answer: Int,
    ) : Exercise

    /** Audio only, pick the Russian word. */
    data class ListenPick(
        override val id: String,
        override val wordId: String?,
        override val expectedMs: Long,
        val word: Word,
        val choices: List<String>,
        val answer: Int,
    ) : Exercise

    /** English shown, type the Russian word on the in-app keyboard. */
    data class TypeWord(
        override val id: String,
        override val wordId: String?,
        override val expectedMs: Long,
        val word: Word,
    ) : Exercise

    /** Five pairs to match. */
    data class Match(
        override val id: String,
        override val wordId: String?,
        override val expectedMs: Long,
        val pairs: List<Word>,
    ) : Exercise

    /** Arrange tiles into the sentence. audioOnly means dictation. */
    data class Build(
        override val id: String,
        override val wordId: String?,
        override val expectedMs: Long,
        val sentence: Sentence,
        val tiles: List<String>,
        val answer: List<String>,
        val audioOnly: Boolean,
    ) : Exercise

    /** Fill the gap in a sentence. */
    data class Cloze(
        override val id: String,
        override val wordId: String?,
        override val expectedMs: Long,
        val sentence: Sentence,
        val before: String,
        val after: String,
        val choices: List<String>,
        val answer: Int,
    ) : Exercise

    /** Say the sentence aloud. */
    data class Speak(
        override val id: String,
        override val wordId: String?,
        override val expectedMs: Long,
        val sentence: Sentence,
    ) : Exercise

    /** One spoken-speed drill card with a time limit. */
    data class DrillCard(
        override val id: String,
        override val wordId: String?,
        override val expectedMs: Long,
        val instruction: String,
        val model: DrillModel,
        val cue: String,
        val choices: List<String>,
        val answer: Int,
        val limitMs: Long,
    ) : Exercise
}
