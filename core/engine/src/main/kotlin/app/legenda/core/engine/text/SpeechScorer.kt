package app.legenda.core.engine.text

import kotlin.math.roundToInt

data class WordHit(val word: String, val hit: Boolean)

data class SpeechScore(val percent: Int, val words: List<WordHit>)

object SpeechScorer {
    private const val NEAR_MATCH_MIN_LETTERS = 4

    /** LCS alignment over normalized words; near matches (edit distance <= 1 for 4+ letters) count. */
    fun score(heard: String, expected: String): SpeechScore {
        val target = expand(Ru.tokens(expected))
        if (target.isEmpty()) return SpeechScore(0, emptyList())
        val spoken = expand(Ru.normalize(heard).split(' ').filter { it.isNotEmpty() }).map { it.normalised }
        val hits = alignedHits(target.map { it.normalised }, spoken)
        val hitCount = hits.count { it }
        return SpeechScore(
            percent = (hitCount * 100.0 / target.size).roundToInt(),
            words = target.mapIndexed { index, token -> WordHit(token.display, hits[index]) },
        )
    }

    private class Token(val display: String, val normalised: String)

    /** Spells out digit tokens, so that a recogniser's 25 matches двадцать пять. */
    private fun expand(tokens: List<String>): List<Token> = tokens.flatMap { token ->
        val number = numeral(token)
        if (number == null) {
            listOf(Token(token, Ru.normalize(token)))
        } else {
            Ru.tokens(RuNumbers.words(number)).map { Token(it, Ru.normalize(it)) }
        }
    }

    private fun numeral(token: String): Int? =
        token.takeIf { t -> t.isNotEmpty() && t.all { it in '0'..'9' } }?.toIntOrNull()?.takeIf { it in 0..9999 }

    private fun matches(expected: String, heard: String): Boolean =
        expected == heard || (expected.length >= NEAR_MATCH_MIN_LETTERS && Edits.withinOneEdit(expected, heard))

    private fun alignedHits(target: List<String>, spoken: List<String>): List<Boolean> {
        val n = target.size
        val m = spoken.size
        val best = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                best[i][j] = if (matches(target[i], spoken[j])) {
                    best[i + 1][j + 1] + 1
                } else {
                    maxOf(best[i + 1][j], best[i][j + 1])
                }
            }
        }
        val hits = MutableList(n) { false }
        var i = 0
        var j = 0
        while (i < n && j < m) {
            when {
                matches(target[i], spoken[j]) -> {
                    hits[i] = true
                    i++
                    j++
                }
                best[i + 1][j] >= best[i][j + 1] -> i++
                else -> j++
            }
        }
        return hits
    }
}
