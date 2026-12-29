package app.legenda.core.engine.session

import app.legenda.core.engine.model.Sentence
import app.legenda.core.engine.model.Word
import app.legenda.core.engine.srs.MemoryState
import kotlin.random.Random

/** Weakest words first. Formats get harder as stability grows; strong words also get a sentence. */
internal class ReviewPlan(private val random: Random) {
    private val items = Items(random)

    private enum class Tier { NEW_OR_WEAK, FAMILIAR, STRONG }

    private class Planned(val unitId: String, val exercise: Exercise)

    fun build(
        words: List<Word>,
        sentences: List<Sentence>,
        pool: List<Word>,
        stateOf: (String) -> MemoryState?,
        speaking: Boolean,
        limit: Int,
    ): List<Exercise> {
        val due = words.distinctBy { it.id }
        if (limit <= 0 || due.isEmpty()) return emptyList()
        val candidates = (pool + due).distinctBy { it.id }
        val ordered = due.sortedBy { stateOf(it.id)?.stability ?: NEW_STABILITY }
        val usedSentences = mutableSetOf<String>()
        val planned = mutableListOf<Planned>()

        for (word in ordered) {
            val tier = tierOf(stateOf(word.id)?.stability)
            planned += Planned(word.unitId, wordItem(word, tier, candidates))
            if (tier == Tier.STRONG) {
                sentenceItem(word, sentences, usedSentences, speaking)?.let { planned += it }
            }
        }
        return interleaveByUnit(planned.take(limit).map { it.unitId to it.exercise })
    }

    private fun tierOf(stability: Double?): Tier = when {
        stability == null || stability < FAMILIAR_DAYS -> Tier.NEW_OR_WEAK
        stability < STRONG_DAYS -> Tier.FAMILIAR
        else -> Tier.STRONG
    }

    private fun wordItem(word: Word, tier: Tier, candidates: List<Word>): Exercise {
        val id = "review:${word.id}"
        val primary: Exercise? = when (tier) {
            Tier.NEW_OR_WEAK -> items.meaning(id, word, candidates)
            Tier.FAMILIAR -> if (random.nextBoolean()) {
                items.listen(id, word, candidates)
            } else {
                items.russian(id, word, candidates)
            }
            Tier.STRONG -> items.typed(id, word)
        }
        return primary
            ?: items.typed(id, word)
            ?: items.russian(id, word, candidates)
            ?: items.teach(id, word, null)
    }

    private fun sentenceItem(
        word: Word,
        sentences: List<Sentence>,
        used: MutableSet<String>,
        speaking: Boolean,
    ): Planned? {
        val sentence = sentences.firstOrNull { it.id !in used && Sentences.containsWord(it, word) } ?: return null
        used += sentence.id
        val id = "review:${sentence.id}"
        val exercise: Exercise? = if (speaking && random.nextBoolean()) {
            items.speak(id, sentence, word.id)
        } else {
            items.cloze(id, sentence, word.id) ?: items.build(id, sentence, word.id, audioOnly = false)
        }
        return exercise?.let { Planned(sentence.id.take(UNIT_ID_LENGTH), it) }
    }

    private companion object {
        const val NEW_STABILITY = -1.0
        const val FAMILIAR_DAYS = 2.0
        const val STRONG_DAYS = 12.0
        const val UNIT_ID_LENGTH = 5
    }
}
