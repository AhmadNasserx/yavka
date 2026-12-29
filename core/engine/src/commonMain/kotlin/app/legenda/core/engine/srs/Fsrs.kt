package app.legenda.core.engine.srs

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong

/** FSRS-4.5 memory model. Stability is in days; times are epoch milliseconds. */
object Fsrs {
    const val TARGET_RETENTION = 0.9

    private val w = doubleArrayOf(
        0.4872, 1.4003, 3.7145, 13.8206, 5.1618, 1.2298, 0.8975, 0.031, 1.6474,
        0.1367, 1.0461, 2.1072, 0.0793, 0.3246, 1.587, 0.2272, 2.8755,
    )
    private const val DECAY = -0.5
    private const val FACTOR = 19.0 / 81.0
    private const val DAY_MILLIS = 86_400_000L
    private const val AGAIN_DELAY_MS = 600_000L
    private const val MAX_INTERVAL_DAYS = 365L
    private const val MIN_STABILITY = 0.01
    private const val MIN_DIFFICULTY = 1.0
    private const val MAX_DIFFICULTY = 10.0
    private const val GOOD_RATING = 3

    fun next(state: MemoryState?, grade: Grade, now: Long): MemoryState {
        if (state == null) {
            val stability = max(w[grade.ordinal], MIN_STABILITY)
            return MemoryState(
                stability = stability,
                difficulty = initialDifficulty(grade),
                reps = 1,
                lapses = 0,
                lastReview = now,
                due = now + delayMillis(grade, stability),
            )
        }
        val retention = retrievability(state, now)
        val difficulty = state.difficulty
        val previous = max(state.stability, MIN_STABILITY)
        val grown = if (grade == Grade.AGAIN) {
            min(previous, lapseStability(difficulty, previous, retention))
        } else {
            successStability(difficulty, previous, retention, grade)
        }
        val stability = max(grown, MIN_STABILITY)
        return MemoryState(
            stability = stability,
            difficulty = nextDifficulty(difficulty, grade),
            reps = state.reps + 1,
            lapses = state.lapses + if (grade == Grade.AGAIN) 1 else 0,
            lastReview = now,
            due = now + delayMillis(grade, stability),
        )
    }

    fun retrievability(state: MemoryState, now: Long): Double =
        recall(elapsedDays(state.lastReview, now), max(state.stability, MIN_STABILITY))

    /** Wrong is AGAIN; hinted or slower than 2x expected is HARD; faster than 0.6x expected is EASY; otherwise GOOD. */
    fun grade(correct: Boolean, latencyMs: Long, expectedMs: Long, hinted: Boolean): Grade {
        val expected = max(expectedMs, 1L).toDouble()
        val latency = latencyMs.toDouble()
        return when {
            !correct -> Grade.AGAIN
            hinted || latency > 2.0 * expected -> Grade.HARD
            latency < 0.6 * expected -> Grade.EASY
            else -> Grade.GOOD
        }
    }

    private fun recall(elapsedDays: Double, stability: Double): Double =
        (1.0 + FACTOR * elapsedDays / stability).pow(DECAY)

    private fun elapsedDays(lastReview: Long, now: Long): Double =
        max(0L, now - lastReview).toDouble() / DAY_MILLIS

    private fun successStability(difficulty: Double, stability: Double, retention: Double, grade: Grade): Double {
        val hardPenalty = if (grade == Grade.HARD) w[15] else 1.0
        val easyBonus = if (grade == Grade.EASY) w[16] else 1.0
        val growth = exp(w[8]) * (11.0 - difficulty) * stability.pow(-w[9]) *
            (exp(w[10] * (1.0 - retention)) - 1.0) * hardPenalty * easyBonus
        return stability * (growth + 1.0)
    }

    private fun lapseStability(difficulty: Double, stability: Double, retention: Double): Double =
        w[11] * difficulty.pow(-w[12]) * ((stability + 1.0).pow(w[13]) - 1.0) * exp(w[14] * (1.0 - retention))

    private fun nextDifficulty(difficulty: Double, grade: Grade): Double {
        val drift = difficulty - w[6] * (rating(grade) - GOOD_RATING)
        return (w[7] * initialDifficulty(Grade.GOOD) + (1.0 - w[7]) * drift)
            .coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)
    }

    private fun initialDifficulty(grade: Grade): Double =
        (w[4] - (rating(grade) - GOOD_RATING) * w[5]).coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)

    private fun rating(grade: Grade): Int = grade.ordinal + 1

    private fun delayMillis(grade: Grade, stability: Double): Long =
        if (grade == Grade.AGAIN) AGAIN_DELAY_MS else intervalDays(stability) * DAY_MILLIS

    private fun intervalDays(stability: Double): Long =
        (stability / FACTOR * (TARGET_RETENTION.pow(1.0 / DECAY) - 1.0))
            .roundToLong()
            .coerceIn(1L, MAX_INTERVAL_DAYS)
}
