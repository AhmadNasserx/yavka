package app.legenda.feature.games.logic

import app.legenda.core.engine.text.RuNumbers
import kotlin.random.Random

/** One band of the numbers station: what it reads, how fast and through how much static. */
data class StationLevel(
    val name: String,
    val from: Int,
    val to: Int,
    /** How many numbers one transmission holds; phone style reads three pairs. */
    val count: Int,
    val rate: Float,
    val static: Float,
)

/** One transmission: the numbers read out, the words the voice says and the digits that answer it. */
data class Transmission(val numbers: List<Int>, val level: Int) {
    val spoken: String get() = numbers.joinToString(", ") { RuNumbers.words(it) }
    val digits: String get() = numbers.joinToString("") { it.toString() }
    val shown: String get() = numbers.joinToString(" ")
}

data class StationVerdict(val correct: Boolean, val transmission: Transmission, val typed: String, val levelUp: Boolean)

/**
 * The numbers station: endless rounds, three lives, a level up after every [PER_LEVEL] right answers.
 * Pure state, so the screen and its tests drive it the same way. Typed answers ignore spaces and dashes.
 */
class StationGame(seed: Long) {
    private val random = Random(seed)
    private var rightInLevel = 0
    private var last: List<Int> = emptyList()

    var lives: Int = LIVES
        private set
    var score: Int = 0
        private set
    var level: Int = 0
        private set
    var current: Transmission = draw()
        private set

    val over: Boolean get() = lives <= 0
    val levelInfo: StationLevel get() = LEVELS[level]

    fun answer(typed: String): StationVerdict {
        check(!over) { "The game is over" }
        val clean = typed.filter { it.isDigit() }
        val heard = current
        val correct = clean == heard.digits
        var levelUp = false
        if (correct) {
            score++
            rightInLevel++
            if (rightInLevel >= PER_LEVEL && level < LEVELS.lastIndex) {
                level++
                rightInLevel = 0
                levelUp = true
            }
        } else {
            lives--
        }
        return StationVerdict(correct, heard, clean, levelUp)
    }

    /** Moves on to a fresh transmission once the learner has seen the verdict. */
    fun next(): Transmission {
        check(!over) { "The game is over" }
        current = draw()
        return current
    }

    private fun draw(): Transmission {
        val band = LEVELS[level]
        var numbers: List<Int>
        do {
            numbers = List(band.count) { random.nextInt(band.from, band.to + 1) }
        } while (numbers == last && band.to - band.from > 0)
        last = numbers
        return Transmission(numbers, level)
    }

    companion object {
        const val LIVES = 3
        const val PER_LEVEL = 5
        const val MAX_DIGITS = 6

        val LEVELS = listOf(
            StationLevel("0 to 10", 0, 10, 1, rate = 0.8f, static = 0.10f),
            StationLevel("0 to 20", 0, 20, 1, rate = 0.85f, static = 0.15f),
            StationLevel("0 to 100", 0, 100, 1, rate = 0.9f, static = 0.20f),
            StationLevel("0 to 1000", 0, 1000, 1, rate = 0.95f, static = 0.25f),
            StationLevel("Phone numbers", 10, 99, 3, rate = 1.0f, static = 0.30f),
            StationLevel("0 to 9999", 0, 9999, 1, rate = 1.05f, static = 0.35f),
        )
    }
}
