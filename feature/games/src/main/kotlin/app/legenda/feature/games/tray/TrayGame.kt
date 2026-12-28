package app.legenda.feature.games.tray

import app.legenda.core.engine.model.TrayItem
import app.legenda.core.engine.model.TraySet
import kotlin.random.Random

enum class TrayQuestionKind {
    /** The tray comes back with one item gone: which word is missing? */
    GONE,

    /** Which of these was on the tray? */
    PICK,

    /** Here is the emoji: what is it called? */
    NAME,
}

/** One question. [target] is the item the question is about; [answer] indexes it in [choices]. */
data class TrayQuestion(
    val kind: TrayQuestionKind,
    val target: TrayItem,
    val choices: List<TrayItem>,
    val answer: Int,
)

data class TrayRound(
    val number: Int,
    val items: List<TrayItem>,
    val memoriseMs: Long,
    val questions: List<TrayQuestion>,
)

data class TrayOutcome(val correct: Boolean, val points: Int, val bonus: Int, val fast: Boolean)

/**
 * Kim's game rules: 5 items at first, one more every two rounds up to 12, each round from one set
 * with the unusable emoji removed. Three questions a round, in rotation. Three lives, 10 points a
 * right answer and up to 5 for speed when there is a time limit.
 */
class TrayGame(
    sets: List<TraySet>,
    private val random: Random = Random.Default,
    usable: (TrayItem) -> Boolean = { true },
) {
    private val pools: List<List<TrayItem>> = sets
        .map { set -> set.items.filter(usable).distinctBy { it.ru }.distinctBy { it.emoji } }
        .filter { it.size >= MIN_ITEMS }

    /** Every usable item, used as a source of wrong answers that were never on this tray. */
    private val everyItem: List<TrayItem> = pools.flatten()

    init {
        require(pools.isNotEmpty()) { "No tray set has $MIN_ITEMS usable items" }
    }

    var round = 0
        private set

    var lives = LIVES
        private set

    var score = 0
        private set

    var answered = 0
        private set

    var correct = 0
        private set

    var fastAnswers = 0
        private set

    var combo = 0
        private set

    var bestCombo = 0
        private set

    private val missedItems = mutableListOf<TrayItem>()

    /** Items asked about and answered wrongly, once each, in the order they were asked. */
    val missed: List<TrayItem> get() = missedItems.distinctBy { it.ru }

    val isOver: Boolean get() = lives == 0

    fun nextRound(): TrayRound {
        round++
        val pool = pools.random(random)
        val count = minOf(itemCount(round), pool.size)
        val items = pool.shuffled(random).take(count)
        val kinds = List(QUESTIONS_PER_ROUND) { TrayQuestionKind.entries[(round - 1 + it) % TrayQuestionKind.entries.size] }
        val questions = kinds.map { kind -> question(kind, items, pool) }
        return TrayRound(round, items, memoriseMs(round), questions)
    }

    /** Scores one answer. [elapsedMs] is active time since the question was shown. */
    fun answer(question: TrayQuestion, chosen: Int, elapsedMs: Long, timed: Boolean): TrayOutcome {
        val right = chosen == question.answer
        val fast = right && elapsedMs <= FAST_LIMIT_MS
        val bonus = if (right && timed) {
            ((QUESTION_MS - elapsedMs).coerceIn(0L, QUESTION_MS) * BONUS_MAX / QUESTION_MS).toInt()
        } else {
            0
        }
        val points = if (right) BASE_POINTS + bonus else 0
        answered++
        if (right) {
            correct++
            if (fast) fastAnswers++
            combo++
            bestCombo = maxOf(bestCombo, combo)
            score += points
        } else {
            combo = 0
            lives--
            missedItems += question.target
        }
        return TrayOutcome(right, points, bonus, fast)
    }

    /**
     * GONE and NAME use items that are on the tray as the wrong words, so only the target can fit.
     * PICK needs words that were never on the tray: first the set's own leftovers, then other sets.
     */
    private fun question(kind: TrayQuestionKind, items: List<TrayItem>, pool: List<TrayItem>): TrayQuestion {
        val target = items.random(random)
        val distractors = when (kind) {
            TrayQuestionKind.GONE, TrayQuestionKind.NAME ->
                items.filter { it != target }.shuffled(random).take(CHOICES - 1)
            TrayQuestionKind.PICK -> {
                val onTray = items.map { it.ru }.toSet()
                val onEmoji = items.map { it.emoji }.toSet()
                (pool.shuffled(random) + everyItem.shuffled(random))
                    .filter { it.ru !in onTray && it.emoji !in onEmoji }
                    .distinctBy { it.ru }
                    .distinctBy { it.emoji }
                    .take(CHOICES - 1)
            }
        }
        return choose(kind, target, distractors)
    }

    private fun choose(kind: TrayQuestionKind, target: TrayItem, distractors: List<TrayItem>): TrayQuestion {
        check(distractors.size == CHOICES - 1) { "Not enough distinct words for $kind" }
        val options = (listOf(target) + distractors).shuffled(random)
        return TrayQuestion(kind, target, options, options.indexOf(target))
    }

    companion object {
        const val LIVES = 3
        const val CHOICES = 4
        const val QUESTIONS_PER_ROUND = 3
        const val MIN_ITEMS = 5
        const val MAX_ITEMS = 12
        const val BASE_POINTS = 10
        const val BONUS_MAX = 5L
        const val QUESTION_MS = 10_000L
        const val FAST_LIMIT_MS = 4_000L

        /** 5 items for rounds 1 and 2, then one more every two rounds up to 12. */
        fun itemCount(round: Int): Int = minOf(MAX_ITEMS, 5 + (round - 1) / 2)

        /** 9 seconds at first, shrinking by half a second a round to 5 seconds. */
        fun memoriseMs(round: Int): Long = 9_000L - 500L * minOf(round - 1, 8)
    }
}
