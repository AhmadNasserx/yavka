package app.legenda.core.engine.text

object Ru {
    private const val STRESS = '\u0301'
    private const val HYPHEN = '-'
    private const val VOWELS = "аеёиоуыэюя"
    private val CYRILLIC_WORD = Regex("[\u0400-\u0484\u0487-\u052F\u1C80-\u1C88\u1D2B\u1D78\u2DE0-\u2DFF\uA640-\uA69F\uFE2E\uFE2F]+")
    private val SIMPLE: Map<Char, String> = mapOf(
        'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'ж' to "zh", 'з' to "z",
        'и' to "i", 'к' to "k", 'л' to "l", 'м' to "m", 'н' to "n", 'о' to "o", 'п' to "p",
        'р' to "r", 'с' to "s", 'т' to "t", 'у' to "u", 'ф' to "f", 'х' to "kh", 'ц' to "ts",
        'ч' to "ch", 'ш' to "sh", 'щ' to "shch", 'ы' to "y", 'э' to "e",
    )

    /** Removes stress marks (U+0301). */
    fun strip(s: String): String = s.replace(STRESS.toString(), "")

    /** Strips stress, lowercases, maps ё to е, drops punctuation and collapses spaces. */
    fun normalize(s: String): String =
        words(strip(s)).joinToString(" ") { it.lowercase().replace('ё', 'е') }

    /** Words for tile building: punctuation removed, stress kept. */
    fun tokens(s: String): List<String> = words(s)

    /**
     * Readable passport-style transliteration without stress, for example Алексе́й -> Alexei.
     * Capitals of word-initial letters are kept; all-capital words stay all capitals.
     */
    fun latin(s: String): String = strip(s).replace(CYRILLIC_WORD) { transliterateWord(it.value) }

    /** Splits on whitespace and punctuation. A stress mark stays with its word; a hyphen only joins letters. */
    private fun words(text: String): List<String> {
        val source = text.replace('\u2010', HYPHEN).replace('\u2011', HYPHEN)
        val result = mutableListOf<String>()
        val current = StringBuilder()
        fun flush() {
            if (current.isNotEmpty()) {
                result += current.toString()
                current.clear()
            }
        }
        source.forEachIndexed { index, c ->
            val innerHyphen = c == HYPHEN &&
                source.getOrNull(index - 1)?.isLetterOrDigit() == true &&
                source.getOrNull(index + 1)?.isLetterOrDigit() == true
            when {
                c.isLetterOrDigit() -> current.append(c)
                c == STRESS && current.isNotEmpty() -> current.append(c)
                innerHyphen -> current.append(c)
                else -> flush()
            }
        }
        flush()
        return result
    }

    private fun transliterateWord(word: String): String {
        val lower = word.lowercase()
        val allCaps = word.length > 1 && word.all { it.isUpperCase() }
        val out = StringBuilder()
        var i = 0
        while (i < lower.length) {
            val c = lower[i]
            val next = lower.getOrNull(i + 1)
            val (piece, length) = when {
                c == 'к' && next == 'с' -> "x" to 2
                (c == 'и' || c == 'ы') && next == 'й' && i + 2 == lower.length -> "y" to 2
                else -> pieceFor(c, lower.getOrNull(i - 1)) to 1
            }
            out.append(
                when {
                    allCaps -> piece.uppercase()
                    i == 0 && word[i].isUpperCase() -> piece.replaceFirstChar { it.uppercaseChar() }
                    else -> piece
                },
            )
            i += length
        }
        return out.toString()
    }

    private fun pieceFor(c: Char, prev: Char?): String {
        val afterStart = prev == null || prev == 'ъ' || prev == 'ь'
        val afterVowel = prev != null && VOWELS.indexOf(prev) >= 0
        return when (c) {
            'е' -> if (afterStart) "ye" else "e"
            'ё' -> if (afterVowel) "o" else "yo"
            'ю' -> if (afterVowel) "u" else "yu"
            'я' -> if (afterVowel) "a" else "ya"
            'й' -> if (afterStart) "y" else "i"
            'ъ', 'ь' -> ""
            else -> SIMPLE[c] ?: c.toString()
        }
    }
}
