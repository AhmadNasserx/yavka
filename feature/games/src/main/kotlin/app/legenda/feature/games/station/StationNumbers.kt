package app.legenda.feature.games.station

import app.legenda.core.engine.text.RuNumbers
import kotlin.random.Random

enum class NumberKind { UNDER_TEN, UNDER_TWENTY, UNDER_HUNDRED, UNDER_THOUSAND, PHONE, YEARS }

/**
 * One round. [answer] is what the learner must type, without spaces. [shown] is the digit form
 * for the reveal, [spoken] is what the voice reads and [words] is the stressed word form.
 */
data class StationRound(
    val kind: NumberKind,
    val answer: String,
    val shown: String,
    val spoken: String,
    val words: String,
    val level: Int,
    val rate: Float,
    val static: Float,
)

object StationNumbers {
    const val MAX_DIGITS = 6
    const val YEAR_FIRST = 1900
    const val YEAR_LAST = 2025
    private const val FIXED_LEVELS = 6
    private const val RATE_CAP = 1.15f
    private const val STATIC_CAP = 0.6f

    /** Levels 1 to 6 each have one kind of number; from level 7 on every kind is mixed in. */
    fun kindFor(level: Int, random: Random): NumberKind = when (level) {
        1 -> NumberKind.UNDER_TEN
        2 -> NumberKind.UNDER_TWENTY
        3 -> NumberKind.UNDER_HUNDRED
        4 -> NumberKind.UNDER_THOUSAND
        5 -> NumberKind.PHONE
        6 -> NumberKind.YEARS
        else -> NumberKind.entries.random(random)
    }

    /** The name a level has on the level card. Levels from 7 on mix everything. */
    fun levelName(level: Int): String = when (level) {
        1 -> "0 to 10"
        2 -> "0 to 20"
        3 -> "0 to 100"
        4 -> "0 to 1000"
        5 -> "Phone numbers"
        6 -> "Big numbers"
        else -> "Mixed"
    }

    /** Speed and static for a level. The static at level 7 starts at 0.15 and climbs to 0.6. */
    fun rate(level: Int): Float = when {
        level <= 1 -> 0.9f
        level == 2 -> 0.95f
        level <= 4 -> 1.0f
        level == 5 -> 1.0f
        level == 6 -> 1.05f
        else -> minOf(RATE_CAP, 1.05f + 0.03f * (level - 6))
    }

    fun static(level: Int): Float = when {
        level <= 1 -> 0f
        level == 2 -> 0.05f
        level <= 4 -> 0.10f
        level <= 6 -> 0.12f
        else -> minOf(STATIC_CAP, 0.15f + 0.07f * (level - 7))
    }

    fun make(kind: NumberKind, level: Int, random: Random): StationRound {
        val rate = rate(level)
        val static = static(level)
        return when (kind) {
            NumberKind.UNDER_TEN -> plain(kind, random.nextInt(0, 11), level, rate, static)
            NumberKind.UNDER_TWENTY -> plain(kind, random.nextInt(0, 21), level, rate, static)
            NumberKind.UNDER_HUNDRED -> plain(kind, random.nextInt(0, 101), level, rate, static)
            NumberKind.UNDER_THOUSAND -> plain(kind, random.nextInt(0, 1001), level, rate, static)
            NumberKind.YEARS -> plain(kind, random.nextInt(YEAR_FIRST, YEAR_LAST + 1), level, rate, static)
            NumberKind.PHONE -> phone(List(3) { random.nextInt(0, 100) }, level, rate, static)
        }
    }

    /** Typed digits are right when they name the same number; phone numbers must match all six digits. */
    fun matches(round: StationRound, typed: String): Boolean {
        if (typed.isEmpty() || typed.length > MAX_DIGITS || typed.any { !it.isDigit() }) return false
        return if (round.kind == NumberKind.PHONE) {
            typed == round.answer
        } else {
            typed.trimStart('0').ifEmpty { "0" } == round.answer
        }
    }

    /** Pairs read as "ноль пять" when the first digit is a zero, so 05 is not read as "пять". */
    fun pairWords(pair: Int): String = if (pair < 10) "ноль ${RuNumbers.words(pair)}" else RuNumbers.words(pair)

    private fun plain(kind: NumberKind, value: Int, level: Int, rate: Float, static: Float) = StationRound(
        kind = kind,
        answer = value.toString(),
        shown = value.toString(),
        spoken = RuNumbers.words(value),
        words = RuNumbers.words(value),
        level = level,
        rate = rate,
        static = static,
    )

    private fun phone(pairs: List<Int>, level: Int, rate: Float, static: Float): StationRound {
        val words = pairs.joinToString(", ") { pairWords(it) }
        return StationRound(
            kind = NumberKind.PHONE,
            answer = pairs.joinToString("") { "%02d".format(it) },
            shown = pairs.joinToString(" ") { "%02d".format(it) },
            spoken = words,
            words = words,
            level = level,
            rate = rate,
            static = static,
        )
    }
}
