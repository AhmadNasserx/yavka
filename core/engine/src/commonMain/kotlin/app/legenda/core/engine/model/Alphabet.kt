package app.legenda.core.engine.model

import kotlinx.serialization.Serializable

/** Content of content/extras/alphabet.json. */
@Serializable
data class Alphabet(val groups: List<LetterGroup>)

@Serializable
data class LetterGroup(
    val id: String,
    val title: String,
    val strategy: String,
    val letters: List<Letter>,
    val decode: List<Pair2>,
)

@Serializable
data class Letter(
    val id: String,
    val upper: String,
    val lower: String,
    val translit: String,
    val sound: String,
    val hint: String,
    val words: List<Pair2>,
    val confusable: List<String>,
)

@Serializable
data class Pair2(val ru: String, val en: String)
