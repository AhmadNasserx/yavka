package app.legenda.feature.field.logic

import org.junit.Assert.assertEquals
import org.junit.Test

class FieldResultsTest {

    @Test
    fun longestRunOfRightAnswers() {
        assertEquals(0, longestRun(emptyList()))
        assertEquals(3, longestRun(listOf(true, true, true, false, true)))
        assertEquals(0, longestRun(listOf(false, false)))
        assertEquals(2, longestRun(listOf(true, false, true, true)))
    }

    @Test
    fun activeTimeLeavesOutThePauses() {
        var now = 1_000L
        val time = ActiveTime { now }
        time.resume()
        now = 4_000L
        time.pause()
        now = 9_000L
        assertEquals(3_000L, time.millis())
        time.resume()
        now = 10_000L
        assertEquals(4_000L, time.millis())
    }

    @Test
    fun pausingTwiceCountsOnce() {
        var now = 0L
        val time = ActiveTime { now }
        time.resume()
        now = 5L
        time.pause()
        time.pause()
        now = 50L
        assertEquals(5L, time.millis())
    }
}
