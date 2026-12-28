package app.legenda.feature.games.cipher

import kotlin.math.max

/**
 * Walks a [CipherPlan] and keeps the honest counts for the session result. A wrong quiz comes back
 * [RETRY_GAP] items later, inside its own batch, until it is answered right once. Times are the
 * caller's active milliseconds, so time in the background never makes an answer slow.
 */
class CipherEngine(plan: List<CipherItem>) {

    private class Slot(val item: CipherItem, var answeredOnce: Boolean)

    private val queue = plan.map { Slot(it, answeredOnce = false) }.toMutableList()
    private var cursor = 0
    private var presentedAt = 0L
    private var verdict: CipherVerdict? = null

    /** Every step of the plan, cards included. */
    val size: Int = plan.size

    /** Steps finished so far: cards passed, quizzes answered right, decode words answered. */
    var finished = 0
        private set

    /** Graded items answered for the first time. */
    var answered = 0
        private set

    /** Graded items right on the first try. */
    var correct = 0
        private set

    /** First-try right answers given within [FAST_LIMIT_MS]. */
    var fastAnswers = 0
        private set

    /** Consecutive first-try right answers. */
    var combo = 0
        private set

    var bestCombo = 0
        private set

    val current: CipherItem? get() = queue.getOrNull(cursor)?.item

    val isDone: Boolean get() = cursor >= queue.size

    /** The verdict of the current item, once it has been answered. */
    val lastVerdict: CipherVerdict? get() = verdict

    fun start(nowMs: Long) {
        presentedAt = nowMs
    }

    /** Answers the current quiz or decode item. Returns null for cards, and for a second answer to the same item. */
    fun answer(chosen: Int, nowMs: Long): CipherVerdict? {
        val slot = queue.getOrNull(cursor) ?: return null
        if (verdict != null) return null
        val expected = when (val item = slot.item) {
            is Quiz -> item.answer
            is DecodeItem -> item.answer
            is LetterCard -> return null
        }
        val isQuiz = slot.item is Quiz
        val right = chosen == expected
        if (!slot.answeredOnce) {
            slot.answeredOnce = true
            answered++
            if (right) {
                correct++
                if (nowMs - presentedAt <= FAST_LIMIT_MS) fastAnswers++
                combo++
                bestCombo = max(bestCombo, combo)
            } else {
                combo = 0
            }
        }
        val requeue = !right && isQuiz
        if (requeue) insertRetry(slot)
        if (right || !isQuiz) finished++
        return CipherVerdict(chosen, right, requeue).also { verdict = it }
    }

    /** Moves on after a card or after the verdict of a graded item. Does nothing while a graded item is unanswered. */
    fun next(nowMs: Long) {
        val slot = queue.getOrNull(cursor) ?: return
        if (slot.item is LetterCard) {
            finished++
        } else if (verdict == null) {
            return
        }
        cursor++
        verdict = null
        presentedAt = nowMs
    }

    private fun insertRetry(slot: Slot) {
        val block = slot.item.block
        var end = cursor + 1
        while (end < queue.size && queue[end].item.block == block) end++
        queue.add(minOf(cursor + RETRY_GAP, end), Slot(slot.item, answeredOnce = true))
    }

    companion object {
        const val RETRY_GAP = 3
        const val FAST_LIMIT_MS = 5_000L
    }
}
