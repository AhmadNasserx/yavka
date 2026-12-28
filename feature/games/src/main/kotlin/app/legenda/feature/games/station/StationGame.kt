package app.legenda.feature.games.station

import kotlin.math.max
import kotlin.random.Random

data class StationOutcome(val round: StationRound, val correct: Boolean, val award: Int)

/**
 * The numbers game rules: three lives, a level every [ROUNDS_PER_LEVEL] right rounds, one free
 * "Again" per round and half of the round's points for each further replay.
 */
class StationGame(private val random: Random = Random.Default) {

    var lives = LIVES
        private set

    var score = 0
        private set

    /** Rounds answered; each round is one attempt. */
    var answered = 0
        private set

    var rightRounds = 0
        private set

    var combo = 0
        private set

    var bestCombo = 0
        private set

    var highestLevel = 1
        private set

    /** Right answers given within [QUICK_LIMIT_MS] of the number being read. */
    var quickRounds = 0
        private set

    /** Answered rounds whose voice finished, so they count as listened. */
    var heard = 0
        private set

    private val wrongRounds = mutableListOf<StationRound>()
    private var previous: StationRound? = null
    private var current: StationRound? = null

    /** "Again" presses on the current round. The first one is free. */
    var replays = 0
        private set

    /** Wrong rounds in the order they were asked. */
    val missed: List<StationRound> get() = wrongRounds

    val level: Int get() = 1 + rightRounds / ROUNDS_PER_LEVEL

    val isOver: Boolean get() = lives == 0

    /** Starts the next round. Never repeats the number of the round before. */
    fun nextRound(): StationRound {
        var round: StationRound
        do {
            round = StationNumbers.make(StationNumbers.kindFor(level, random), level, random)
        } while (round.answer == previous?.answer)
        previous = round
        current = round
        replays = 0
        highestLevel = max(highestLevel, level)
        return round
    }

    fun replay() {
        replays++
    }

    fun paidReplays(): Int = max(0, replays - 1)

    /** Points the current round is worth before replays are paid for. */
    fun roundPoints(): Int = current?.let { POINTS_PER_LEVEL * it.level } ?: 0

    /** Answers the current round once. Returns null when there is no open round. */
    fun submit(typed: String, spokenFully: Boolean, quick: Boolean): StationOutcome? {
        val round = current ?: return null
        current = null
        val right = StationNumbers.matches(round, typed)
        val points = POINTS_PER_LEVEL * round.level
        val award = if (right) (points - paidReplays() * points / 2).coerceAtLeast(0) else 0
        answered++
        if (spokenFully) heard++
        if (right) {
            rightRounds++
            if (quick) quickRounds++
            combo++
            bestCombo = max(bestCombo, combo)
            score += award
        } else {
            combo = 0
            lives--
            wrongRounds += round
        }
        return StationOutcome(round, right, award)
    }

    companion object {
        const val LIVES = 3
        const val ROUNDS_PER_LEVEL = 4
        const val POINTS_PER_LEVEL = 10
        const val QUICK_LIMIT_MS = 6_000L
    }
}
