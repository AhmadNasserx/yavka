package app.legenda.feature.home.logic

import app.legenda.core.engine.progress.Rank
import kotlin.math.ceil

object Format {
    private const val SECONDS_PER_REVIEW = 12

    /** An honest estimate: about 12 seconds a word, at least one minute. */
    fun reviewMinutes(words: Int): Int {
        if (words <= 0) return 0
        return maxOf(1, ceil(words * SECONDS_PER_REVIEW / 60.0).toInt())
    }

    /** "14 words are fading. 3 minutes." */
    fun fadingLine(words: Int): String {
        val noun = if (words == 1) "word is" else "words are"
        val minutes = reviewMinutes(words)
        val unit = if (minutes == 1) "minute" else "minutes"
        return "$words $noun fading. $minutes $unit."
    }

    /** A fixed tilt of up to two degrees per label, as if glued in by hand. Stable for a unit. */
    fun tiltDegrees(unitId: String): Float = (Math.floorMod(unitId.hashCode(), 5) - 2).toFloat()

    fun hour(hour: Int): String = "%02d:00".format(hour)

    fun minutesOf(ms: Long): Int = (ms / 60_000L).toInt()

    fun rankFraction(xp: Int, rank: Rank, next: Rank?): Float {
        if (next == null) return 1f
        val span = (next.minXp - rank.minXp).coerceAtLeast(1)
        return ((xp - rank.minXp).toFloat() / span).coerceIn(0f, 1f)
    }

    /** Level estimate in the course's own words. Honest: it reports the stage being worked, not a test result. */
    fun levelLine(stageCefr: String?, stageIlr: String?, learned: Int): String =
        if (stageCefr == null || stageIlr == null || learned == 0) {
            "Not started. The course begins at A1, ILR 0+ to 1."
        } else {
            "Working through $stageCefr, ILR $stageIlr"
        }
}
