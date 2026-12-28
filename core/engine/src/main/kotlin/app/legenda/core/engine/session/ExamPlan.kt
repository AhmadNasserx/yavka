package app.legenda.core.engine.session

import app.legenda.core.engine.model.CourseUnit
import app.legenda.core.engine.model.Sentence
import kotlin.random.Random

/**
 * Twenty-four items spread across the units. Nothing is taught and nothing is spoken. Each unit's words
 * and sentences are shuffled once, so a retake draws a different test and no item repeats within one exam.
 */
internal class ExamPlan(private val random: Random) {
    private val items = Items(random)
    private val formats = Format.entries

    private enum class Format { MEANING, RUSSIAN, CLOZE, LISTEN, TYPE, BUILD }

    private class Walk<T>(private val entries: List<T>) {
        private var cursor = 0

        fun next(): T? {
            if (entries.isEmpty()) return null
            val entry = entries[cursor % entries.size]
            cursor++
            return entry
        }
    }

    fun build(units: List<CourseUnit>): List<Exercise> {
        if (units.isEmpty()) return emptyList()
        val candidates = units.flatMap { it.words }.distinctBy { it.id }
        val words = units.map { Walk(it.words.shuffled(random)) }
        val sentences = units.map { Walk(it.sentences.shuffled(random)) }
        val out = mutableListOf<Exercise>()
        for (i in 0 until ITEMS) {
            val unitIndex = i % units.size
            val unit = units[unitIndex]
            val format = formats[(i / units.size + unitIndex) % formats.size]
            val word = words[unitIndex].next() ?: continue
            val id = "exam:$i"
            val item: Exercise? = when (format) {
                Format.MEANING -> items.meaning(id, word, candidates)
                Format.RUSSIAN -> items.russian(id, word, candidates)
                Format.LISTEN -> items.listen(id, word, candidates)
                Format.TYPE -> items.typed(id, word)
                Format.CLOZE -> sentences[unitIndex].next()?.let { sentence ->
                    items.cloze(id, sentence, wordIn(sentence, unit)) ?: items.build(id, sentence, wordIn(sentence, unit), audioOnly = false)
                }
                Format.BUILD -> sentences[unitIndex].next()?.let { sentence ->
                    items.build(id, sentence, wordIn(sentence, unit), audioOnly = false)
                }
            }
            out += item ?: items.russian(id, word, candidates) ?: items.typed(id, word) ?: continue
        }
        return out
    }

    private fun wordIn(sentence: Sentence, unit: CourseUnit): String? =
        Sentences.wordFor(sentence, unit.words)?.id

    private companion object {
        const val ITEMS = 24
    }
}
