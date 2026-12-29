package app.legenda.core.engine.progress

import kotlin.math.min

object XpRules {
    private const val MAX_XP = 60
    private const val MAX_COMBO = 15
    private const val COMBO_STEP = 5
    private const val COMBO_BONUS = 2
    private const val PERFECT_BONUS = 5
    private const val STEP_BONUS = 8

    /** Correct answers, combo bonus, perfect bonus and first-completion bonus; about 15 to 40 XP per session. */
    fun xp(r: SessionResult): Int {
        if (r.total <= 0 || r.correct <= 0) return 0
        val correct = min(r.correct, r.total)
        val combo = r.bestCombo.coerceIn(0, MAX_COMBO) / COMBO_STEP * COMBO_BONUS
        val perfect = if (correct == r.total) PERFECT_BONUS else 0
        val step = if (r.step != null) STEP_BONUS else 0
        return min(MAX_XP, correct + combo + perfect + step)
    }
}
