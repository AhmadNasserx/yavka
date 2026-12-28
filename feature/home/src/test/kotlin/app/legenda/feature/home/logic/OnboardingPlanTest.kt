package app.legenda.feature.home.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingPlanTest {
    @Test
    fun pacesMatchTheGoalsTheSettingsAccept() {
        assertEquals(listOf(20, 40, 70, 110), OnboardingPlan.paces.map { it.xp })
        assertEquals(listOf(5, 10, 15, 25), OnboardingPlan.paces.map { it.minutes })
    }

    @Test
    fun levelsOpenStagesAndOnlyZeroStartsWithTheCipher() {
        assertEquals(listOf(1, 1, 2, 3), OnboardingPlan.levels.map { OnboardingPlan.unlockedStage(it) })
        assertTrue(OnboardingPlan.startsWithCipher(OnboardingPlan.levels[0]))
        assertFalse(OnboardingPlan.levels.drop(1).any { OnboardingPlan.startsWithCipher(it) })
    }

    @Test
    fun hoursReadAsClockTimes() {
        assertEquals("07:00", OnboardingPlan.hourLabel(7))
        assertEquals("19:00", OnboardingPlan.hourLabel(19))
        assertEquals("23:00", OnboardingPlan.hourLabel(40))
    }
}
