package app.legenda.widget

import app.legenda.core.engine.model.Word
import app.legenda.core.engine.srs.MemoryState

internal enum class PocketSource { DUE, PRACTICE, PREVIEW }

/** The card on the widget. Only a [PocketSource.DUE] card is graded; the others are practice or preview. */
internal data class PocketCard(
    val word: Word,
    val source: PocketSource,
    val revealed: Boolean,
)

internal object PocketLogic {

    fun firstDue(due: List<Word>, after: String?): Word? = due.firstOrNull { it.id != after }

    /** The word after [after] in course order, wrapping around. The first word when [after] is not in the list. */
    fun following(words: List<Word>, after: String?): Word? {
        if (words.isEmpty()) return null
        val index = words.indexOfFirst { it.id == after }
        return words[(index + 1) % words.size]
    }

    fun canReveal(card: PocketCard?, wordId: String): Boolean =
        card != null && card.word.id == wordId && !card.revealed

    fun canGrade(card: PocketCard?, wordId: String): Boolean =
        card != null && card.word.id == wordId && card.revealed && card.source == PocketSource.DUE

    fun canAdvance(card: PocketCard?, wordId: String): Boolean =
        card != null && card.word.id == wordId && card.revealed && card.source != PocketSource.DUE

    fun isDue(memory: MemoryState?, nowMillis: Long): Boolean = memory != null && memory.due <= nowMillis

    /**
     * A card is replaced when the app has moved on: a DUE card that is no longer due, an unrevealed practice card
     * once a due word exists, or a preview card once learned words exist.
     */
    fun needsReplacement(card: PocketCard, isDue: Boolean, hasDueWords: Boolean, hasLearnedWords: Boolean): Boolean =
        when (card.source) {
            PocketSource.DUE -> !isDue
            PocketSource.PRACTICE -> !card.revealed && hasDueWords
            PocketSource.PREVIEW -> hasLearnedWords || (!card.revealed && hasDueWords)
        }
}
