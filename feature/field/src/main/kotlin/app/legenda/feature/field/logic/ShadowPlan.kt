package app.legenda.feature.field.logic

import app.legenda.core.engine.model.Sentence
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.text.Ru
import kotlin.random.Random

/** Pure timing and selection for shadowing. The word highlight has no callbacks, so it is estimated. */
object ShadowPlan {
    const val PHRASES_PER_RUN = 8
    val RATES = listOf(0.7f, 0.85f, 1f)

    /** Added to each word's vowel count, so that a word without vowels still takes time. */
    private const val WORD_BASE = 1
    private const val VOWELS = "аеёиоуыэюя"
    private const val FALLBACK_MS_PER_LETTER = 70L
    private val LESSONS = setOf(UnitStep.LESSON_1, UnitStep.LESSON_2, UnitStep.LESSON_3)

    fun phrases(pool: List<Sentence>, seed: Long): List<Sentence> =
        pool.shuffled(Random(seed)).take(PHRASES_PER_RUN)

    /** Units with at least one lesson done. */
    fun learnedUnits(stepsDone: Map<String, Set<UnitStep>>): List<String> =
        stepsDone.filter { (_, steps) -> steps.any { it in LESSONS } }.keys.sorted()

    /** Weight of each word: its vowel count plus a constant. ё counts as a vowel because it is written with ё. */
    fun wordWeights(ru: String): List<Int> = Ru.tokens(ru).map { word ->
        val letters = Ru.strip(word).lowercase()
        WORD_BASE + letters.count { it in VOWELS }
    }

    /** Index of the word that is spoken at [elapsedMs] when the phrase takes [totalMs] in all. */
    fun wordAt(weights: List<Int>, totalMs: Long, elapsedMs: Long): Int {
        if (weights.isEmpty()) return -1
        if (totalMs <= 0L || elapsedMs <= 0L) return 0
        val sum = weights.sum().toDouble()
        val target = elapsedMs.toDouble() / totalMs * sum
        var running = 0.0
        for ((index, weight) in weights.withIndex()) {
            running += weight
            if (target < running) return index
        }
        return weights.lastIndex
    }

    /**
     * The duration of the phrase at [rate], scaled from the first measured playback at [measuredRate].
     * Without a measurement, a rough estimate from the letters is used.
     */
    fun durationAt(measuredMs: Long?, measuredRate: Float, rate: Float, ru: String): Long {
        if (measuredMs == null || measuredMs <= 0L) return estimateMs(ru, rate)
        return (measuredMs * measuredRate / rate.coerceAtLeast(0.1f)).toLong()
    }

    /** A rough duration used when no playback has been measured yet. */
    fun estimateMs(ru: String, rate: Float): Long {
        val letters = Ru.strip(ru).count { it.isLetter() }
        return (letters * FALLBACK_MS_PER_LETTER / rate.coerceAtLeast(0.1f)).toLong()
    }
}
