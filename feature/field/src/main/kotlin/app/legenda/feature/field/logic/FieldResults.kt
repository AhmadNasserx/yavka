package app.legenda.feature.field.logic

import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.progress.SessionResult

/** Results of the field games. The repository pays each one once; speed has no meaning here, so fastAnswers is 0. */
object FieldResults {
    const val INTERCEPT = "intercept"
    const val OPERATION = "operation"
    const val SHADOW = "shadow"
    const val ISLAND_PREFIX = "island:"

    fun intercept(unitId: String, correct: Int, total: Int, bestCombo: Int, listened: Int, durationMs: Long) =
        SessionResult(
            kind = null,
            source = INTERCEPT,
            unitId = unitId,
            step = UnitStep.INTERCEPT,
            correct = correct,
            total = total,
            fastAnswers = 0,
            bestCombo = bestCombo,
            spoken = 0,
            listened = listened,
            durationMs = durationMs,
        )

    /** [step] is null for practice that does not pass the unit: a blown scene that was left, or a scene left midway. */
    fun operation(unitId: String, step: UnitStep?, good: Int, replies: Int, bestCombo: Int, durationMs: Long) =
        SessionResult(
            kind = null,
            source = OPERATION,
            unitId = unitId,
            step = step,
            correct = good,
            total = replies,
            fastAnswers = 0,
            bestCombo = bestCombo,
            spoken = 0,
            listened = 0,
            durationMs = durationMs,
        )

    fun shadow(unitId: String?, phrases: Int, spoken: Int, listened: Int, durationMs: Long) =
        SessionResult(
            kind = null,
            source = SHADOW,
            unitId = unitId,
            step = null,
            correct = phrases,
            total = phrases,
            fastAnswers = 0,
            bestCombo = 0,
            spoken = spoken,
            listened = listened,
            durationMs = durationMs,
        )

    fun island(islandId: String, managed: Int, lines: Int, spoken: Int, listened: Int, durationMs: Long) =
        SessionResult(
            kind = null,
            source = ISLAND_PREFIX + islandId,
            unitId = null,
            step = null,
            correct = managed,
            total = lines,
            fastAnswers = 0,
            bestCombo = 0,
            spoken = spoken,
            listened = listened,
            durationMs = durationMs,
        )
}

/** Longest run of true values. Used for the best combo of right answers. */
fun longestRun(flags: Iterable<Boolean>): Int {
    var best = 0
    var run = 0
    for (flag in flags) {
        run = if (flag) run + 1 else 0
        if (run > best) best = run
    }
    return best
}

/** Time spent on screen, leaving out the time the app was in the background. */
class ActiveTime(private val now: () -> Long) {
    private var total = 0L
    private var since: Long? = null

    fun resume() {
        if (since == null) since = now()
    }

    fun pause() {
        since?.let { total += now() - it }
        since = null
    }

    fun millis(): Long = total + (since?.let { now() - it } ?: 0L)
}
