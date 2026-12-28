package app.legenda.feature.games.cipher

import app.legenda.core.engine.model.Letter
import app.legenda.core.engine.model.Pair2

/** One step of a cipher group. [block] is the batch it belongs to; the decode words form the last block. */
sealed interface CipherItem {
    val block: Int
}

data class LetterCard(val letter: Letter, override val block: Int) : CipherItem

enum class QuizKind {
    /** Read the sound, pick the letter. */
    SOUND_TO_LETTER,

    /** Read the letter, pick what it does. */
    LETTER_TO_SOUND,

    /** Read the sound, pick it among letters that look or sound alike. */
    TELL_APART,
}

/** One answer option. [letter] is set for letter options; [note] explains why a wrong option is wrong. */
data class Choice(val text: String, val letter: Letter?, val note: String)

data class Quiz(
    val kind: QuizKind,
    val target: Letter,
    val choices: List<Choice>,
    val answer: Int,
    override val block: Int,
) : CipherItem {
    /** Shown after a right answer. */
    val explanation: String get() = target.hint
}

/** Read the Russian word, pick its meaning. [choices] are English meanings, [answer] indexes them. */
data class DecodeItem(
    val word: Pair2,
    val choices: List<String>,
    val answer: Int,
    override val block: Int,
) : CipherItem

/** The result of one answer. [requeued] is true when a wrong quiz comes back a few items later. */
data class CipherVerdict(val chosen: Int, val correct: Boolean, val requeued: Boolean)
