package app.legenda.feature.field.logic

import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.progress.SessionReward
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.progress.StreakState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FieldFinisherTest {

    private val result = FieldResults.intercept("s1u01", correct = 3, total = 3, bestCombo = 3, listened = 3, durationMs = 1000)
    private val reward = SessionReward(10, null, StreakState(1, 1, null, 0, emptySet()), false, emptyList(), null, false)

    @Test
    fun aFinishedSessionIsSavedOnceEvenWhenTappedTwice() = runTest {
        val saved = mutableListOf<SessionResult>()
        val finisher = FieldFinisher(this) { saved += it; reward }
        finisher.finish(result)
        finisher.finish(result)
        advanceUntilIdle()
        finisher.finish(result)
        advanceUntilIdle()
        assertEquals(1, saved.size)
        assertEquals(FinishState.Done(reward), finisher.state.value)
    }

    @Test
    fun aFailedSaveOffersARetryThatPaysOnce() = runTest {
        var attempts = 0
        val finisher = FieldFinisher(this) {
            attempts++
            if (attempts == 1) throw IllegalStateException("disk full")
            reward
        }
        finisher.finish(result)
        advanceUntilIdle()
        assertEquals(FinishState.Failed(FieldFinisher.SAVE_FAILED), finisher.state.value)
        finisher.retry()
        advanceUntilIdle()
        assertEquals(FinishState.Done(reward), finisher.state.value)
        assertEquals(2, attempts)
        finisher.retry()
        advanceUntilIdle()
        assertEquals(2, attempts)
    }

    @Test
    fun theSaveRunsInTheGivenScopeAndIsNotCancelledByTheCaller() = runTest {
        val scope = TestScope(StandardTestDispatcher(testScheduler))
        var saved = false
        val finisher = FieldFinisher(scope) {
            saved = true
            reward
        }
        finisher.finish(result)
        scope.advanceUntilIdle()
        assertTrue(saved)
        assertEquals(FinishState.Done(reward), finisher.state.value)
    }

    @Test
    fun aFailureWithoutAMessageStillSaysSomething() = runTest {
        val finisher = FieldFinisher(this) { throw IllegalStateException() }
        finisher.finish(result)
        advanceUntilIdle()
        val failed = finisher.state.value as FinishState.Failed
        assertTrue(failed.message.isNotBlank())
    }

    @Test
    fun resultsKeepTheStepOnlyWhenThePlayIsAPass() {
        val pass = FieldResults.operation("s1u06", UnitStep.OPERATION, good = 4, replies = 5, bestCombo = 2, durationMs = 9)
        assertEquals(UnitStep.OPERATION, pass.step)
        val practice = FieldResults.operation("s1u06", null, good = 4, replies = 5, bestCombo = 2, durationMs = 9)
        assertEquals(null, practice.step)
        assertEquals(0, practice.fastAnswers)
        assertEquals(0, practice.listened)
    }

    @Test
    fun interceptAndIslandResultsCarryTheirSources() {
        assertEquals("intercept", result.source)
        assertEquals(UnitStep.INTERCEPT, result.step)
        assertEquals(null, result.kind)
        val island = FieldResults.island("i5", managed = 2, lines = 6, spoken = 1, listened = 6, durationMs = 5)
        assertEquals("island:i5", island.source)
        assertEquals(null, island.step)
        assertEquals(2, island.correct)
        assertEquals(6, island.total)
    }

    @Test
    fun shadowResultCountsPhrasesAsCorrectAndTotal() {
        val shadow = FieldResults.shadow(null, phrases = 5, spoken = 3, listened = 4, durationMs = 7)
        assertEquals(5, shadow.correct)
        assertEquals(5, shadow.total)
        assertEquals(3, shadow.spoken)
        assertEquals(4, shadow.listened)
        assertEquals(null, shadow.unitId)
    }
}
