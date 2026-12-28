package app.legenda.core.engine.progress

object DailyOrders {
    /** Three orders, deterministic per day, varied, achievable in about 10 minutes together. */
    fun forDay(epochDay: Long, hasReviews: Boolean, speaking: Boolean): List<DailyOrder> = TODO()
}
