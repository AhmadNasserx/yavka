package app.legenda.feature.field.logic

import app.legenda.core.engine.text.Ru

/**
 * Word-by-word fading of a Russian line. Pass 1 hides about a third of the words, pass 2 about two thirds,
 * and pass 3 leaves only the first letter of each word. The same line and pass always give the same text.
 */
object FadeMask {
    const val PASSES = 3
    private val WORD = Regex("[\\p{L}\\u0301]+")
    private const val BLANK = '_'

    fun masked(line: String, pass: Int, seed: Long): String {
        val words = WORD.findAll(line).toList()
        if (words.isEmpty()) return line
        val initialsOnly = pass >= PASSES
        val hideCount = hiddenCount(words.size, pass)
        val order = words.indices.shuffled(kotlin.random.Random(seed))
        val hidden = order.take(hideCount).toSet()
        val out = StringBuilder()
        var last = 0
        words.forEachIndexed { index, match ->
            out.append(line, last, match.range.first)
            out.append(
                when {
                    initialsOnly -> initialOf(match.value)
                    index in hidden -> blanks(match.value)
                    else -> match.value
                },
            )
            last = match.range.last + 1
        }
        out.append(line, last, line.length)
        return out.toString()
    }

    enum class Kind { PLAIN, HIDDEN, INITIAL }

    /** One piece of a line for drawing: visible text, a printed bar of the same width, or an initial and a bar. */
    data class Piece(val text: String, val kind: Kind)

    /** The line in pieces, in order, so that the same text can be drawn as bars. Joined, the texts give the line. */
    fun pieces(line: String, pass: Int, seed: Long): List<Piece> {
        val words = WORD.findAll(line).toList()
        val order = words.indices.shuffled(kotlin.random.Random(seed))
        val hidden = order.take(hiddenCount(words.size, pass)).toSet()
        val out = mutableListOf<Piece>()
        var last = 0
        words.forEachIndexed { index, match ->
            if (match.range.first > last) out += Piece(line.substring(last, match.range.first), Kind.PLAIN)
            val word = match.value
            out += when {
                pass >= PASSES -> Piece(word, Kind.INITIAL)
                index in hidden -> Piece(word, Kind.HIDDEN)
                else -> Piece(word, Kind.PLAIN)
            }
            last = match.range.last + 1
        }
        if (last < line.length) out += Piece(line.substring(last), Kind.PLAIN)
        return out
    }

    /** A seed for one line of one island. Pass numbers are not part of it, so each pass keeps the same order. */
    fun seed(islandId: String, line: Int): Long = "$islandId#$line".hashCode().toLong()

    fun hiddenCount(words: Int, pass: Int): Int = when {
        pass >= PASSES -> words
        pass <= 1 -> Math.round(words / 3.0).toInt()
        else -> Math.round(words * 2 / 3.0).toInt()
    }

    private fun initialOf(word: String): String {
        val letters = Ru.strip(word)
        return letters.take(1) + BLANK.toString().repeat((letters.length - 1).coerceAtLeast(0))
    }

    private fun blanks(word: String): String = BLANK.toString().repeat(Ru.strip(word).length)
}
