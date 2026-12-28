package app.legenda.core.engine.progress

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StreaksTest {

    private val today = 100L

    private fun streak(
        count: Int = 0,
        best: Int = count,
        lastDay: Long? = null,
        houses: Int = 0,
        covered: Set<Long> = emptySet(),
    ) = StreakState(count, best, lastDay, houses, covered)

    @Test
    fun firstEverActivityStartsAStreakOfOne() {
        val result = Streaks.onActivity(streak(), today)
        assertEquals(streak(count = 1, best = 1, lastDay = today), result)
    }

    @Test
    fun activityOnTheSameDayChangesNothing() {
        val s = streak(count = 3, best = 5, lastDay = today, houses = 1)
        assertEquals(s, Streaks.onActivity(s, today))
    }

    @Test
    fun consecutiveDayExtendsTheStreakAndKeepsBest() {
        val result = Streaks.onActivity(streak(count = 3, best = 5, lastDay = today - 1), today)
        assertEquals(streak(count = 4, best = 5, lastDay = today), result)
    }

    @Test
    fun oneMissedDayIsCoveredBySafeHouseAndJoinsCoveredDays() {
        val result = Streaks.onActivity(streak(count = 3, best = 5, lastDay = today - 2, houses = 1), today)
        assertEquals(streak(count = 5, best = 5, lastDay = today, houses = 0, covered = setOf(today - 1)), result)
    }

    @Test
    fun missedDaysWithoutEnoughSafeHousesRestartTheStreak() {
        val result = Streaks.onActivity(streak(count = 4, best = 9, lastDay = today - 2, houses = 0), today)
        assertEquals(streak(count = 1, best = 9, lastDay = today, houses = 0), result)
    }

    @Test
    fun twoMissedDaysNeedTwoSafeHousesAllOrNothing() {
        val short = Streaks.onActivity(streak(count = 4, best = 4, lastDay = today - 3, houses = 1), today)
        assertEquals(streak(count = 1, best = 4, lastDay = today, houses = 1), short)

        val covered = Streaks.onActivity(streak(count = 4, best = 4, lastDay = today - 3, houses = 2), today)
        assertEquals(7, covered.count)
        assertEquals(setOf(today - 2, today - 1), covered.coveredDays)
        assertEquals(1, covered.safeHouses)
    }

    @Test
    fun everySevenDayMilestoneEarnsASafeHouseUpToTwo() {
        assertEquals(1, Streaks.onActivity(streak(count = 6, best = 6, lastDay = today - 1), today).safeHouses)
        assertEquals(2, Streaks.onActivity(streak(count = 6, best = 6, lastDay = today - 1, houses = 2), today).safeHouses)
        assertEquals(0, Streaks.onActivity(streak(count = 5, best = 5, lastDay = today - 1), today).safeHouses)
    }

    @Test
    fun aMilestoneReachedByCoveredDaysIsEarned() {
        val result = Streaks.onActivity(streak(count = 6, best = 6, lastDay = today - 2, houses = 1), today)
        assertEquals(8, result.count)
        assertEquals(1, result.safeHouses)
    }

    @Test
    fun currentLeavesTodayOpenAndDoesNotConsumeHouses() {
        val open = streak(count = 3, best = 3, lastDay = today - 1, houses = 1)
        assertEquals(open, Streaks.current(open, today))
        val done = streak(count = 3, best = 3, lastDay = today, houses = 1)
        assertEquals(done, Streaks.current(done, today))
    }

    @Test
    fun currentShowsCoveredDaysAsSettled() {
        val result = Streaks.current(streak(count = 3, best = 3, lastDay = today - 2, houses = 1), today)
        assertEquals(streak(count = 4, best = 4, lastDay = today - 1, houses = 0, covered = setOf(today - 1)), result)
    }

    @Test
    fun currentShowsZeroWhenTheGapCanNoLongerBeCovered() {
        val result = Streaks.current(streak(count = 4, best = 9, lastDay = today - 2, houses = 0), today)
        assertEquals(streak(count = 0, best = 9, lastDay = today - 2, houses = 0), result)
    }

    @Test
    fun activityAfterCurrentMatchesActivityOnTheStoredState() {
        val states = listOf(
            streak(count = 3, best = 3, lastDay = today - 1, houses = 1),
            streak(count = 3, best = 5, lastDay = today - 2, houses = 1),
            streak(count = 4, best = 9, lastDay = today - 2, houses = 0),
            streak(count = 4, best = 4, lastDay = today - 3, houses = 2),
            streak(count = 6, best = 6, lastDay = today - 2, houses = 1),
            streak(count = 2, best = 2, lastDay = today),
            streak(),
        )
        for (s in states) {
            val direct = Streaks.onActivity(s, today)
            val afterCurrent = Streaks.onActivity(Streaks.current(s, today), today)
            assertEquals("state $s", direct, afterCurrent)
            assertEquals("persisted current $s", direct, Streaks.onActivity(Streaks.current(s, today), today))
        }
    }

    @Test
    fun coveredDaysOutsideTheStreakAreDropped() {
        val result = Streaks.onActivity(streak(count = 2, best = 2, lastDay = today - 1, covered = setOf(50L)), today)
        assertTrue(result.coveredDays.isEmpty())
        assertEquals(3, result.count)
    }

    @Test
    fun restartingKeepsBestAndClearsCoveredDays() {
        val result = Streaks.onActivity(
            streak(count = 9, best = 12, lastDay = today - 3, houses = 0, covered = setOf(today - 2)),
            today,
        )
        assertEquals(streak(count = 1, best = 12, lastDay = today, houses = 0), result)
    }
}
