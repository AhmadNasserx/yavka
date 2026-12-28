package app.legenda.core.engine.text

object AnswerChecker {
    private const val MIN_TYPO_LETTERS = 5
    private const val PROTECTED_ENDING = 2

    /** Compares normalised forms: a single typo in one long word is tolerated, an inflection slip is not. */
    fun check(given: String, expected: String): Verdict {
        val typed = Ru.normalize(given)
        val target = Ru.normalize(expected)
        return when {
            typed.isEmpty() -> Verdict.WRONG
            typed == target -> Verdict.EXACT
            isSingleTypo(typed, target) -> Verdict.TYPO
            else -> Verdict.WRONG
        }
    }

    private fun isSingleTypo(typed: String, target: String): Boolean {
        val typedWords = typed.split(' ')
        val targetWords = target.split(' ')
        if (typedWords.size != targetWords.size) return false
        val mismatches = targetWords.indices.filter { typedWords[it] != targetWords[it] }
        if (mismatches.size != 1) return false
        val index = mismatches.single()
        val word = targetWords[index]
        return word.length >= MIN_TYPO_LETTERS &&
            Edits.isSingleEdit(typedWords[index], word) &&
            !changesEnding(typedWords[index], word)
    }

    /** True when the edit reaches one of the last [PROTECTED_ENDING] letters of [target]. */
    private fun changesEnding(typed: String, target: String): Boolean {
        val prefix = commonPrefix(typed, target)
        val shorterLength = minOf(typed.length, target.length)
        var suffix = 0
        while (suffix < shorterLength - prefix &&
            typed[typed.length - 1 - suffix] == target[target.length - 1 - suffix]
        ) {
            suffix++
        }
        val firstAffectedEnd = target.length - suffix
        val lastAffected = maxOf(prefix, firstAffectedEnd - 1)
        return lastAffected >= target.length - PROTECTED_ENDING
    }

    private fun commonPrefix(a: String, b: String): Int {
        var p = 0
        while (p < a.length && p < b.length && a[p] == b[p]) p++
        return p
    }
}
