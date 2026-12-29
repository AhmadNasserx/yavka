package app.legenda.feature.home.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OnboardingTest {
    private val groups = listOf("g1", "g2", "g3", "g4", "g5", "g6")

    @Test
    fun fromZeroWritesNothing() {
        val write = OnboardingPlan.placementWrite(Placement.FROM_ZERO, groups)
        assertNull(write.unlockStage)
        assertEquals(emptyList<String>(), write.cipherGroups)
    }

    @Test
    fun canReadFinishesEveryCipherGroup() {
        val write = OnboardingPlan.placementWrite(Placement.READ_CYRILLIC, groups)
        assertNull(write.unlockStage)
        assertEquals(groups, write.cipherGroups)
    }

    @Test
    fun getByAndComfortableUnlockTheirStage() {
        assertEquals(2, OnboardingPlan.placementWrite(Placement.GET_BY, groups).unlockStage)
        assertEquals(3, OnboardingPlan.placementWrite(Placement.COMFORTABLE, groups).unlockStage)
        assertEquals(emptyList<String>(), OnboardingPlan.placementWrite(Placement.GET_BY, groups).cipherGroups)
    }

    @Test
    fun sevenScreensWithTheNameStepAfterTheIntro() {
        assertEquals(7, OnboardingSteps.COUNT)
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6), listOf(
            OnboardingSteps.INTRO,
            OnboardingSteps.YOU,
            OnboardingSteps.DECODE,
            OnboardingSteps.COVER,
            OnboardingSteps.PLACEMENT,
            OnboardingSteps.PACE,
            OnboardingSteps.REMINDER,
        ))
    }

    @Test
    fun courseLineStandsAlone() {
        assertEquals("The whole course in about a year.", Pace.TEN.courseLine())
    }

    @Test
    fun paceLinesAndGoals() {
        assertEquals("5 minutes a day: the whole course in about two years.", Pace.FIVE.line())
        assertEquals("10 minutes a day: the whole course in about a year.", Pace.TEN.line())
        assertEquals("15 minutes a day: the whole course in about eight months.", Pace.FIFTEEN.line())
        assertEquals("25 minutes a day: the whole course in about five months.", Pace.TWENTY_FIVE.line())
        assertEquals(listOf(20, 40, 70, 110), Pace.entries.map { it.xp })
        assertEquals(Pace.FIFTEEN, Pace.ofXp(70))
        assertEquals(Pace.TEN, Pace.ofXp(999))
    }
}
