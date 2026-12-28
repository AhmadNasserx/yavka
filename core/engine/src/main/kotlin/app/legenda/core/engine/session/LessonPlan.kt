package app.legenda.core.engine.session

import app.legenda.core.engine.model.CourseUnit
import app.legenda.core.engine.model.Word
import app.legenda.core.engine.text.Ru
import kotlin.random.Random

/**
 * One lesson part: 8 new words, 4 sentences and at most 22 items.
 *
 * Budget: 8 Teach, 8 word tests (each word tested once, spaced after its teaching), one Match of five,
 * four sentence items (two Cloze, two Build, the last one a dictation) and one Speak when speaking is on.
 * Each word is tested once in recognition or recall; within a pair the recognition test comes first.
 */
internal class LessonPlan(private val random: Random) {
    private val items = Items(random)

    fun build(unit: CourseUnit, part: Int, speaking: Boolean): List<Exercise> {
        val words = unit.words.drop(WORDS_PER_PART * part).take(WORDS_PER_PART)
        val sentences = unit.sentences.drop(SENTENCES_PER_PART * part).take(SENTENCES_PER_PART)
        val prefix = "${unit.id}:p$part"
        val out = mutableListOf<Exercise>()

        for ((step, index) in SCHEDULE) {
            val word = words.getOrNull(index) ?: continue
            val id = "$prefix:${step.name.lowercase()}:${word.id}"
            val item = when (step) {
                Step.TEACH -> items.teach(id, word, unit.sentences.firstOrNull { Sentences.stemMatches(it, word) })
                Step.RECOGNISE -> recognition(id, word, index, words)
                Step.RECALL -> recall(id, word, index, words)
            }
            out += item ?: continue
        }

        matchWords(words)?.let { out += items.match("$prefix:match", it) }

        sentences.forEachIndexed { position, sentence ->
            val wordId = (Sentences.wordFor(sentence, words) ?: Sentences.wordFor(sentence, unit.words))?.id
            val id = "$prefix:sentence:${sentence.id}"
            val item = when (position % SENTENCE_KINDS) {
                DICTATION_POSITION -> items.build(id, sentence, wordId, audioOnly = true)
                else -> if (position % 2 == 0) {
                    items.cloze(id, sentence, wordId) ?: items.build(id, sentence, wordId, audioOnly = false)
                } else {
                    items.build(id, sentence, wordId, audioOnly = false)
                }
            }
            out += item ?: return@forEachIndexed
        }

        if (speaking) {
            sentences.firstOrNull()?.let { sentence ->
                val wordId = (Sentences.wordFor(sentence, words) ?: Sentences.wordFor(sentence, unit.words))?.id
                out += items.speak("$prefix:speak:${sentence.id}", sentence, wordId)
            }
        }
        return out
    }

    private fun recognition(id: String, word: Word, index: Int, words: List<Word>): Exercise? =
        if ((index / 2) % 2 == 0) items.meaning(id, word, words) else items.listen(id, word, words)

    private fun recall(id: String, word: Word, index: Int, words: List<Word>): Exercise? =
        if (index == 1) items.russian(id, word, words) else items.typed(id, word) ?: items.russian(id, word, words)

    private fun matchWords(words: List<Word>): List<Word>? {
        val chosen = mutableListOf<Word>()
        val russian = mutableSetOf<String>()
        val english = mutableSetOf<String>()
        for (word in words.shuffled(random)) {
            if (chosen.size == MATCH_PAIRS) break
            val ruKey = Ru.normalize(word.ru)
            val enKey = word.en.trim().lowercase()
            if (ruKey in russian || enKey in english) continue
            russian += ruKey
            english += enKey
            chosen += word
        }
        return chosen.takeIf { it.size >= 2 }
    }

    private enum class Step { TEACH, RECOGNISE, RECALL }

    private companion object {
        const val WORDS_PER_PART = 8
        const val SENTENCES_PER_PART = 4
        const val MATCH_PAIRS = 5
        const val SENTENCE_KINDS = 4
        const val DICTATION_POSITION = 3

        val SCHEDULE: List<Pair<Step, Int>> = listOf(
            Step.TEACH to 0, Step.TEACH to 1, Step.TEACH to 2, Step.TEACH to 3,
            Step.RECOGNISE to 0, Step.RECOGNISE to 2,
            Step.TEACH to 4, Step.TEACH to 5,
            Step.RECALL to 1, Step.RECALL to 3,
            Step.TEACH to 6, Step.TEACH to 7,
            Step.RECOGNISE to 4, Step.RECOGNISE to 6,
            Step.RECALL to 5, Step.RECALL to 7,
        )
    }
}
