package app.legenda.feature.session

import app.legenda.core.engine.text.Ru

/** The typing hint: the answer line is set to the correct letters, plus the next one. */
internal object TypeHint {

    /**
     * Keeps the letters the learner has right and reveals one more. Letters are compared without stress
     * marks, case or the letter ё, so a stress-marked answer and an unmarked typed one still line up.
     */
    fun reveal(typed: String, target: String): String {
        val goal = Ru.strip(target)
        val given = comparable(typed)
        val want = comparable(goal)
        var common = 0
        while (common < given.length && common < want.length && given[common] == want[common]) common++
        return goal.take(minOf(goal.length, common + 1))
    }

    private fun comparable(text: String): String = Ru.strip(text).lowercase().replace('ё', 'е')
}
