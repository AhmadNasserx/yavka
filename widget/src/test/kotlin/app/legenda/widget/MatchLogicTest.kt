package app.legenda.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class MatchLogicTest {

    @Test
    fun gladWhenActiveTodayEvenAtNight() {
        assertEquals(VoronMood.GLAD, MatchLogic.mood(hour = 2, activeToday = true, streak = 0))
        assertEquals(VoronMood.GLAD, MatchLogic.mood(hour = 23, activeToday = true, streak = 4))
    }

    @Test
    fun asleepFromElevenUntilSix() {
        assertEquals(VoronMood.ASLEEP, MatchLogic.mood(hour = 23, activeToday = false, streak = 3))
        assertEquals(VoronMood.ASLEEP, MatchLogic.mood(hour = 0, activeToday = false, streak = 0))
        assertEquals(VoronMood.ASLEEP, MatchLogic.mood(hour = 5, activeToday = false, streak = 3))
        assertEquals(VoronMood.IDLE, MatchLogic.mood(hour = 6, activeToday = false, streak = 0))
    }

    @Test
    fun alertAfterEighteenWhenNotActiveWithStreak() {
        assertEquals(VoronMood.ALERT, MatchLogic.mood(hour = 18, activeToday = false, streak = 1))
        assertEquals(VoronMood.ALERT, MatchLogic.mood(hour = 22, activeToday = false, streak = 9))
    }

    @Test
    fun idleWithoutStreakOrBeforeEvening() {
        assertEquals(VoronMood.IDLE, MatchLogic.mood(hour = 18, activeToday = false, streak = 0))
        assertEquals(VoronMood.IDLE, MatchLogic.mood(hour = 17, activeToday = false, streak = 3))
        assertEquals(VoronMood.IDLE, MatchLogic.mood(hour = 9, activeToday = false, streak = 0))
    }

    @Test
    fun lineSaysDoneWhenActiveToday() {
        assertEquals(MatchLine.DONE, MatchLogic.line(hour = 10, activeToday = true))
        assertEquals(MatchLine.DONE, MatchLogic.line(hour = 20, activeToday = true))
    }

    @Test
    fun lineNudgesEveningAfterEighteen() {
        assertEquals(MatchLine.EVENING, MatchLogic.line(hour = 18, activeToday = false))
        assertEquals(MatchLine.FEW_MINUTES, MatchLogic.line(hour = 17, activeToday = false))
    }
}
