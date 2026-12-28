package app.legenda.core.engine.progress

enum class OrderType { EARN_XP, REVIEW_WORDS, PERFECT_SESSION, LISTEN, SPEAK, FAST_ANSWERS, FINISH_STEP, STATION_ROUND }

data class DailyOrder(
    val type: OrderType,
    val title: String,
    val target: Int,
    val progress: Int,
    val reward: Int,
) {
    val done: Boolean get() = progress >= target
}
