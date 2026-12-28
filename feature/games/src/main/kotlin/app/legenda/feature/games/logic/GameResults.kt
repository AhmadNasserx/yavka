package app.legenda.feature.games.logic

import app.legenda.core.engine.progress.SessionResult

/** Results of the games. Speed has no meaning in them, so fastAnswers is 0. */
object GameResults {
    const val STATION = "station"
    const val TRAY = "tray"
    const val CIPHER_PREFIX = "cipher:"

    /** [heard] counts transmissions, each of which was listened to. */
    fun station(right: Int, heard: Int, bestRun: Int, durationMs: Long) =
        result(STATION, right, heard, bestRun, listened = heard, durationMs = durationMs)

    fun tray(right: Int, rounds: Int, bestRun: Int, durationMs: Long) =
        result(TRAY, right, rounds, bestRun, listened = 0, durationMs = durationMs)

    fun cipher(groupId: String, right: Int, total: Int, bestRun: Int, listened: Int, durationMs: Long) =
        result(CIPHER_PREFIX + groupId, right, total, bestRun, listened, durationMs)

    private fun result(source: String, right: Int, total: Int, bestRun: Int, listened: Int, durationMs: Long) =
        SessionResult(
            kind = null,
            source = source,
            unitId = null,
            step = null,
            correct = right,
            total = total,
            fastAnswers = 0,
            bestCombo = bestRun,
            spoken = 0,
            listened = listened,
            durationMs = durationMs,
        )
}

/** Longest run of true values: the best combo of right answers. */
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
