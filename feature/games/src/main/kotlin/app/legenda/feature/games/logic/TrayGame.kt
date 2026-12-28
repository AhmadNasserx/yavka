package app.legenda.feature.games.logic

import app.legenda.core.engine.model.TrayItem
import app.legenda.core.engine.model.TraySet
import kotlin.random.Random

/** What the learner is asked once the cloth comes off. */
enum class TrayAsk {
    /** One item is gone from the tray: which one? */
    GONE,

    /** Four items, one of them was on the tray. */
    WAS_THERE,

    /** One item from the tray is shown: pick its Russian name. */
    NAME,
}

data class TrayRound(
    val number: Int,
    val set: TraySet,
    val tray: List<TrayItem>,
    val showMs: Long,
    val ask: TrayAsk,
    /** The item the question is about. */
    val target: TrayItem,
    val options: List<TrayItem>,
) {
    /** What stays on the tray after the cloth: everything for WAS_THERE and NAME, all but the target for GONE. */
    val after: List<TrayItem> get() = if (ask == TrayAsk.GONE) tray - target else tray
    val answerIndex: Int get() = options.indexOf(target)
}

/**
 * Kim's tray: memorise the objects, the cloth covers them, answer one question. Rounds add items and
 * shorten the look; three misses end the run. The score is the number of rounds answered right.
 */
class TrayGame(private val sets: List<TraySet>, seed: Long) {
    private val random = Random(seed)

    init {
        require(sets.isNotEmpty() && sets.all { it.items.size >= MIN_ITEMS }) { "Every tray needs at least $MIN_ITEMS items" }
    }

    var lives: Int = LIVES
        private set
    var score: Int = 0
        private set
    var round: TrayRound = deal(1)
        private set

    val over: Boolean get() = lives <= 0

    fun answer(index: Int): Boolean {
        check(!over) { "The game is over" }
        val right = index == round.answerIndex
        if (right) score++ else lives--
        return right
    }

    fun next(): TrayRound {
        check(!over) { "The game is over" }
        round = deal(round.number + 1)
        return round
    }

    private fun deal(number: Int): TrayRound {
        val set = sets[(number - 1) % sets.size]
        val size = (MIN_ITEMS + (number - 1)).coerceAtMost(minOf(MAX_ITEMS, set.items.size))
        val tray = set.items.shuffled(random).take(size)
        val ask = TrayAsk.entries[(number - 1) % TrayAsk.entries.size]
        val target = tray.random(random)
        val strangers = sets.flatMap { it.items }.filter { stranger -> tray.none { it.ru == stranger.ru } }
        val decoys = when (ask) {
            TrayAsk.GONE, TrayAsk.NAME -> (tray - target).shuffled(random).take(OPTIONS - 1)
            TrayAsk.WAS_THERE -> strangers.shuffled(random).take(OPTIONS - 1)
        }
        val options = (decoys + target).shuffled(random)
        val showMs = (FIRST_LOOK_MS - (number - 1) * LOOK_STEP_MS).coerceAtLeast(SHORTEST_LOOK_MS)
        return TrayRound(number, set, tray, showMs, ask, target, options)
    }

    companion object {
        const val LIVES = 3
        const val MIN_ITEMS = 8
        const val MAX_ITEMS = 12
        const val OPTIONS = 4
        const val FIRST_LOOK_MS = 9_000L
        const val LOOK_STEP_MS = 700L
        const val SHORTEST_LOOK_MS = 3_000L
    }
}
