package app.legenda.core.engine.session

import app.legenda.core.engine.model.Sentence
import app.legenda.core.engine.model.Word
import app.legenda.core.engine.text.Ru
import kotlin.random.Random

internal class Tiles(val tiles: List<String>, val answer: List<String>)

internal object Sentences {
    private const val STRESS = '\u0301'
    private const val MAX_TILE_DISTRACTORS = 3
    private const val SHORT_WORD = 3
    private const val STEM_MIN_LENGTH = 5
    private const val STEM_CUT = 2

    private class Stem(val source: String, val prefix: String)

    fun tokens(text: String): List<String> = Ru.normalize(text).split(' ').filter { it.isNotEmpty() }

    /** True when the sentence contains the word as an exact run of whole tokens. */
    fun containsWord(sentence: Sentence, word: Word): Boolean {
        val target = tokens(word.ru)
        val found = tokens(sentence.ru)
        if (target.isEmpty()) return false
        return (0..found.size - target.size).any { start ->
            target.indices.all { found[start + it] == target[it] }
        }
    }

    /** The word a sentence exercise is about: the focus if it is a word, else the longest word it contains. */
    fun wordFor(sentence: Sentence, words: List<Word>): Word? {
        val focus = Ru.normalize(sentence.focus)
        var best: Word? = null
        for (word in words) {
            if (!containsWord(sentence, word)) continue
            if (Ru.normalize(word.ru) == focus) return word
            if (best == null || tokens(word.ru).size > tokens(best.ru).size) best = word
        }
        return best
    }

    /** Looser than [containsWord]: inflected forms of the word's tokens also count. */
    fun stemMatches(sentence: Sentence, word: Word): Boolean {
        val stems = tokens(word.ru).map { Stem(it, if (it.length >= STEM_MIN_LENGTH) it.dropLast(STEM_CUT) else it) }
        if (stems.isEmpty()) return false
        val found = tokens(sentence.ru)
        return stems.all { stem ->
            found.any { token ->
                if (stem.source.length <= SHORT_WORD) token == stem.source else token.startsWith(stem.prefix)
            }
        }
    }

    /** The focus as a range of [Sentence.ru], matching whole tokens only; case-insensitive as a fallback. */
    fun focusRange(sentence: Sentence): IntRange? {
        val text = sentence.ru
        val focus = sentence.focus.trim()
        if (focus.isEmpty()) return null
        findWhole(text, focus)?.let { return it }
        val lowered = text.lowercase()
        if (lowered.length != text.length) return null
        return findWhole(lowered, focus.lowercase())
    }

    fun tiles(sentence: Sentence, random: Random): Tiles? {
        val answer = Ru.tokens(sentence.ru)
        if (answer.isEmpty()) return null
        val answerKeys = answer.map { Ru.normalize(it) }.toSet()
        val singles = sentence.distractors.filter { Ru.tokens(it).size == 1 }
        val others = sentence.distractors.filter { Ru.tokens(it).size != 1 }
        val distractors = (singles + others)
            .flatMap { Ru.tokens(it) }
            .filter { Ru.normalize(it) !in answerKeys }
            .distinctBy { Ru.normalize(it) }
            .take(MAX_TILE_DISTRACTORS)
        val all = answer + distractors
        val order = scramble(all.size, answer.size, random)
        return Tiles(order.map { all[it] }, answer)
    }

    /** A shuffle of tile indices in which the answer tokens are not in their correct order. */
    private fun scramble(total: Int, answerCount: Int, random: Random): List<Int> {
        val order = (0 until total).shuffled(random).toMutableList()
        val answerOrder = order.filter { it < answerCount }
        if (answerCount >= 2 && answerOrder == (0 until answerCount).toList()) {
            val first = order.indexOf(0)
            val second = order.indexOf(1)
            order[first] = 1
            order[second] = 0
        }
        return order
    }

    private fun findWhole(text: String, needle: String): IntRange? {
        var from = 0
        while (true) {
            val start = text.indexOf(needle, from)
            if (start < 0) return null
            val end = start + needle.length
            val leftBoundary = start == 0 || !isWordChar(text[start - 1])
            val rightBoundary = end == text.length || !isWordChar(text[end])
            if (leftBoundary && rightBoundary) return start until end
            from = start + 1
        }
    }

    private fun isWordChar(c: Char): Boolean = c.isLetterOrDigit() || c == STRESS || c == '-' || c == '\''
}
