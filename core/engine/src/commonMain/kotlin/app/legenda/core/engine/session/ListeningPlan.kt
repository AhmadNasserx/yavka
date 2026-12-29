package app.legenda.core.engine.session

import app.legenda.core.engine.model.Sentence
import app.legenda.core.engine.model.Word
import kotlin.random.Random

/** Audio-first items only: word recognition by ear and sentence dictation. */
internal class ListeningPlan(private val random: Random) {
    private val items = Items(random)

    fun build(words: List<Word>, sentences: List<Sentence>, pool: List<Word>, limit: Int): List<Exercise> {
        if (limit <= 0) return emptyList()
        val candidates = (pool + words).distinctBy { it.id }
        val wordItems = words.distinctBy { it.id }.shuffled(random).mapNotNull { word ->
            items.listen("listen:${word.id}", word, candidates)
        }
        val sentenceItems = sentences.shuffled(random).mapNotNull { sentence ->
            val wordId = Sentences.wordFor(sentence, words)?.id
            items.build("listen:${sentence.id}", sentence, wordId, audioOnly = true)
        }
        return alternate(wordItems, sentenceItems).take(limit)
    }
}
