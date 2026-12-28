package app.legenda.core.engine.progress

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyOrdersTest {

    private val firstDay = 20_000L
    private val days = firstDay until firstDay + 365

    @Test
    fun everyDayHasThreeDistinctPlainOrdersWithSensibleValues() {
        for (day in days) {
            for (hasReviews in listOf(false, true)) {
                for (speaking in listOf(false, true)) {
                    val orders = DailyOrders.forDay(day, hasReviews, speaking)
                    assertEquals(3, orders.size)
                    assertEquals(3, orders.map { it.type }.distinct().size)
                    for (order in orders) {
                        assertTrue(order.title.isNotBlank())
                        assertFalse(order.title.contains('!'))
                        assertTrue(order.target > 0)
                        assertEquals(0, order.progress)
                        assertTrue("reward ${order.reward}", order.reward in 5..15)
                        assertFalse(order.done)
                    }
                }
            }
        }
    }

    @Test
    fun reviewOrdersNeedReviewsAndSpeakingOrdersNeedSpeaking() {
        for (day in days) {
            val types = DailyOrders.forDay(day, hasReviews = false, speaking = false).map { it.type }
            assertFalse(OrderType.REVIEW_WORDS in types)
            assertFalse(OrderType.SPEAK in types)
        }
    }

    @Test
    fun theSameDayAlwaysGivesTheSameOrders() {
        for (day in days.take(30)) {
            assertEquals(
                DailyOrders.forDay(day, hasReviews = true, speaking = true),
                DailyOrders.forDay(day, hasReviews = true, speaking = true),
            )
        }
    }

    @Test
    fun ordersVaryAcrossTheYear() {
        val sets = days.map { day -> DailyOrders.forDay(day, hasReviews = true, speaking = true).map { it.type }.toSet() }
        assertTrue("distinct sets ${sets.distinct().size}", sets.distinct().size >= 20)
        for (type in listOf(OrderType.EARN_XP, OrderType.REVIEW_WORDS, OrderType.LISTEN, OrderType.SPEAK)) {
            val appearances = sets.count { type in it }
            assertTrue("$type appears $appearances times", appearances >= 30)
        }
    }

    @Test
    fun doneReflectsProgressAgainstTarget() {
        val order = DailyOrder(OrderType.EARN_XP, "Earn 30 XP", target = 30, progress = 29, reward = 10)
        assertFalse(order.done)
        assertTrue(order.copy(progress = 30).done)
    }
}
