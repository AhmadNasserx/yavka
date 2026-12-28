package app.legenda.core.engine.progress

import kotlin.random.Random

object DailyOrders {
    private const val PER_DAY = 3
    private const val DAY_SEED_MULTIPLIER = -7_046_029_254_386_353_131L

    private class Template(val type: OrderType, val title: String, val target: Int, val reward: Int) {
        fun toOrder(): DailyOrder = DailyOrder(type, title, target, progress = 0, reward = reward)
    }

    private val templates = listOf(
        Template(OrderType.EARN_XP, "Earn 30 XP", target = 30, reward = 10),
        Template(OrderType.REVIEW_WORDS, "Review 10 words", target = 10, reward = 8),
        Template(OrderType.PERFECT_SESSION, "Finish one session with no mistakes", target = 1, reward = 12),
        Template(OrderType.LISTEN, "Answer 6 items by ear", target = 6, reward = 8),
        Template(OrderType.SPEAK, "Say 3 sentences aloud", target = 3, reward = 10),
        Template(OrderType.FAST_ANSWERS, "Give 8 quick answers", target = 8, reward = 6),
        Template(OrderType.STATION_ROUND, "Play one numbers station round", target = 1, reward = 8),
    )

    /** Three orders of distinct types, drawn deterministically from the day and the features the learner has. */
    fun forDay(epochDay: Long, hasReviews: Boolean, speaking: Boolean): List<DailyOrder> {
        val eligible = templates.filter { template ->
            when (template.type) {
                OrderType.REVIEW_WORDS -> hasReviews
                OrderType.SPEAK -> speaking
                else -> true
            }
        }
        return eligible
            .shuffled(Random(epochDay * DAY_SEED_MULTIPLIER))
            .take(PER_DAY)
            .map { it.toOrder() }
    }
}
