package app.legenda.core.engine.srs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FsrsTest {

    private val now = 1_700_000_000_000L
    private val day = 86_400_000L

    private fun state(stability: Double, difficulty: Double = 5.0, lastReview: Long = now) = MemoryState(
        stability = stability,
        difficulty = difficulty,
        reps = 3,
        lapses = 0,
        lastReview = lastReview,
        due = lastReview + day,
    )

    @Test
    fun firstReviewOfANewCardUsesTheGradeWeights() {
        val good = Fsrs.next(null, Grade.GOOD, now)
        assertEquals(3.7145, good.stability, 1e-9)
        assertEquals(5.1618, good.difficulty, 1e-9)
        assertEquals(1, good.reps)
        assertEquals(0, good.lapses)
        assertEquals(now + 4 * day, good.due)

        val easy = Fsrs.next(null, Grade.EASY, now)
        assertEquals(13.8206, easy.stability, 1e-9)
        assertEquals(3.932, easy.difficulty, 1e-9)
        assertEquals(now + 14 * day, easy.due)
    }

    @Test
    fun againOnANewCardIsDueInTenMinutesWithoutALapse() {
        val again = Fsrs.next(null, Grade.AGAIN, now)
        assertEquals(0.4872, again.stability, 1e-9)
        assertEquals(7.6214, again.difficulty, 1e-9)
        assertEquals(0, again.lapses)
        assertEquals(now + 600_000L, again.due)
    }

    @Test
    fun secondGoodReviewAfterFourDaysMatchesTheHandComputedValue() {
        val first = Fsrs.next(null, Grade.GOOD, now)
        val second = Fsrs.next(first, Grade.GOOD, now + 4 * day)
        assertEquals(14.8081, second.stability, 1e-4)
        assertEquals(5.1618, second.difficulty, 1e-9)
        assertEquals(2, second.reps)
        assertEquals(now + 19 * day, second.due)
    }

    @Test
    fun retrievabilityAtAFourDayGapIsTheHandComputedValue() {
        val first = Fsrs.next(null, Grade.GOOD, now)
        assertEquals(0.8935, Fsrs.retrievability(first, now + 4 * day), 1e-4)
    }

    @Test
    fun retrievabilityIsNinetyPercentWhenTheGapEqualsStability() {
        assertEquals(0.9, Fsrs.retrievability(state(stability = 10.0), now + 10 * day), 1e-9)
        assertEquals(1.0, Fsrs.retrievability(state(stability = 10.0), now), 1e-12)
    }

    @Test
    fun lapseShrinksStabilityAndCountsALapse() {
        val before = state(stability = 10.0)
        val after = Fsrs.next(before, Grade.AGAIN, now + 10 * day)
        assertEquals(2.5604, after.stability, 1e-4)
        assertTrue(after.stability < before.stability)
        assertEquals(1, after.lapses)
        assertEquals(4, after.reps)
        assertEquals(now + 10 * day + 600_000L, after.due)
    }

    @Test
    fun hardAfterFourDaysMatchesTheHandComputedValue() {
        val hard = Fsrs.next(state(stability = 10.0), Grade.HARD, now + 4 * day)
        assertEquals(12.4259, hard.stability, 1e-4)
    }

    @Test
    fun gradesOrderStabilityFromAgainToEasy() {
        val base = state(stability = 10.0)
        val at = now + 5 * day
        val again = Fsrs.next(base, Grade.AGAIN, at).stability
        val hard = Fsrs.next(base, Grade.HARD, at).stability
        val good = Fsrs.next(base, Grade.GOOD, at).stability
        val easy = Fsrs.next(base, Grade.EASY, at).stability
        assertTrue(again < hard)
        assertTrue(hard < good)
        assertTrue(good < easy)
    }

    @Test
    fun repeatedGoodReviewsGrowStabilityMonotonically() {
        var memory = Fsrs.next(null, Grade.GOOD, now)
        repeat(8) {
            val next = Fsrs.next(memory, Grade.GOOD, memory.due)
            assertTrue(next.stability > memory.stability)
            memory = next
        }
    }

    @Test
    fun sameSessionRepeatsStayFiniteAndNeverShrinkOnSuccess() {
        var memory = Fsrs.next(null, Grade.GOOD, now)
        repeat(20) {
            val next = Fsrs.next(memory, Grade.GOOD, memory.lastReview)
            assertTrue(next.stability.isFinite())
            assertTrue(next.stability >= memory.stability)
            memory = next
        }
        val clockBehind = Fsrs.next(memory, Grade.GOOD, memory.lastReview - day)
        assertTrue(clockBehind.stability.isFinite() && clockBehind.stability > 0.0)
        assertFalse(Fsrs.retrievability(memory, memory.lastReview - day).isNaN())
    }

    @Test
    fun intervalsAreAtLeastADayAndCappedAtAYear() {
        val short = Fsrs.next(state(stability = 0.2), Grade.GOOD, now)
        assertEquals(now + day, short.due)
        val huge = Fsrs.next(state(stability = 1.0e6), Grade.EASY, now)
        assertEquals(now + 365 * day, huge.due)
    }

    @Test
    fun gradeMapsCorrectnessHintsAndLatency() {
        assertEquals(Grade.AGAIN, Fsrs.grade(correct = false, latencyMs = 100, expectedMs = 4000, hinted = false))
        assertEquals(Grade.AGAIN, Fsrs.grade(correct = false, latencyMs = 100, expectedMs = 4000, hinted = true))
        assertEquals(Grade.HARD, Fsrs.grade(correct = true, latencyMs = 1000, expectedMs = 4000, hinted = true))
        assertEquals(Grade.HARD, Fsrs.grade(correct = true, latencyMs = 8001, expectedMs = 4000, hinted = false))
        assertEquals(Grade.EASY, Fsrs.grade(correct = true, latencyMs = 2399, expectedMs = 4000, hinted = false))
        assertEquals(Grade.GOOD, Fsrs.grade(correct = true, latencyMs = 4000, expectedMs = 4000, hinted = false))
        assertEquals(Grade.GOOD, Fsrs.grade(correct = true, latencyMs = 8000, expectedMs = 4000, hinted = false))
    }

    @Test
    fun gradeToleratesAZeroExpectation() {
        assertEquals(Grade.EASY, Fsrs.grade(correct = true, latencyMs = 0, expectedMs = 0, hinted = false))
        assertEquals(Grade.HARD, Fsrs.grade(correct = true, latencyMs = 50, expectedMs = 0, hinted = false))
    }
}
