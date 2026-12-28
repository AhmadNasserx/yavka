package app.legenda.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.legenda.core.data.db.LegendaDatabase
import app.legenda.core.engine.model.Alphabet
import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.CourseUnit
import app.legenda.core.engine.model.LegendPack
import app.legenda.core.engine.model.MethodPack
import app.legenda.core.engine.model.Stage
import app.legenda.core.engine.model.SurvivalPack
import app.legenda.core.engine.model.TrayPack
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.model.UnitSummary
import app.legenda.core.engine.progress.SessionResult
import app.legenda.core.engine.session.SessionKind
import app.legenda.core.engine.srs.Grade
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomProgressRepositoryTest {

    private val day = 20_000L
    private val now = day * 86_400_000L + 3_600_000L

    private lateinit var db: LegendaDatabase
    private lateinit var settings: FakeSettings
    private lateinit var repo: RoomProgressRepository
    private var changes = 0

    private val index = CourseIndex(
        stages = listOf(
            Stage(1, "Stage 1", "Этап 1", "A1", "1", listOf(UnitSummary("s1u01", 1, 1, "t", "т", "g"))),
            Stage(2, "Stage 2", "Этап 2", "A2", "2", listOf(UnitSummary("s2u01", 2, 1, "t", "т", "g"))),
        ),
        words = emptyList(),
    )

    @Before
    fun setUp() {
        db = LegendaDatabase.inMemory(InstrumentationRegistry.getInstrumentation().targetContext)
        settings = FakeSettings()
        repo = RoomProgressRepository(
            db = db,
            course = FakeCourse(index),
            settingsSource = settings,
            clock = AppClock { now },
            days = AppDays { day },
            onChanged = { changes++ },
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun lessonStep(step: UnitStep, unit: String = "s1u01") = SessionResult(
        kind = SessionKind.LESSON,
        source = "lesson",
        unitId = unit,
        step = step,
        correct = 9,
        total = 10,
        fastAnswers = 1,
        bestCombo = 4,
        spoken = 0,
        listened = 0,
        durationMs = 90_000L,
    )

    private suspend fun current(): ProgressState = repo.state.first()

    @Test
    fun recordAnswerCreatesThenUpdatesTheCard() = runBlocking {
        assertNull(repo.memory("s1u01w01"))
        repo.recordAnswer("s1u01w01", Grade.GOOD)
        val first = repo.memory("s1u01w01")
        assertNotNull(first)
        repo.recordAnswer("s1u01w01", Grade.EASY)
        assertEquals(2, repo.memory("s1u01w01")?.reps)
        assertEquals(2, changes)
    }

    @Test
    fun finishAwardsXpRecordsTheStepAndUpdatesState() = runBlocking {
        val reward = repo.finish(lessonStep(UnitStep.LESSON_1))
        assertTrue(reward.xp > 0)

        val state = current()
        assertEquals(reward.xp, state.xp)
        assertEquals(reward.xp, state.todayXp)
        assertEquals(setOf(UnitStep.LESSON_1), state.stepsDone["s1u01"])
        assertEquals(UnitStep.LESSON_2, state.nextStep)
        assertEquals("s1u01", state.currentUnitId)
    }

    @Test
    fun repeatingAStepEarnsXpButNoLabelOrSecondStep() = runBlocking {
        repo.finish(lessonStep(UnitStep.LESSON_1))
        val again = repo.finish(lessonStep(UnitStep.LESSON_1))
        assertTrue(again.xp > 0)
        assertNull(again.labelUnlocked)
        assertEquals(1, current().stepsDone["s1u01"]?.size)
    }

    @Test
    fun completingAllSixStepsUnlocksLabelAndNextStage() = runBlocking {
        var labelled: String? = null
        for (step in UnitStep.entries) {
            labelled = repo.finish(lessonStep(step)).labelUnlocked ?: labelled
        }
        assertEquals("s1u01", labelled)
        val state = current()
        assertEquals(2, state.unlockedStage)
        assertEquals("s2u01", state.currentUnitId)
    }

    @Test
    fun goalIsReachedOnlyOnce() = runBlocking {
        settings.update { it.copy(dailyGoalXp = 1) }
        val first = repo.finish(lessonStep(UnitStep.LESSON_1))
        assertTrue(first.goalReached)
        val second = repo.finish(lessonStep(UnitStep.LESSON_2))
        assertFalse(second.goalReached)
    }

    @Test
    fun submitScoreReportsNewBestOnlyWhenHigher() = runBlocking {
        assertTrue(repo.submitScore("station", 5))
        assertFalse(repo.submitScore("station", 3))
        assertTrue(repo.submitScore("station", 7))
        assertEquals(7, current().stationBest)
    }

    @Test
    fun finishCipherShowsInState() = runBlocking {
        repo.finishCipher("g1")
        repo.finishCipher("g1")
        assertEquals(setOf("g1"), current().cipherDone)
    }

    @Test
    fun setStageUnlockedNeverLowersTheStage() = runBlocking {
        repo.setStageUnlocked(3)
        repo.setStageUnlocked(2)
        assertEquals(3, current().unlockedStage)
    }

    @Test
    fun resetClearsProgress() = runBlocking {
        repo.recordAnswer("s1u01w01", Grade.GOOD)
        repo.finish(lessonStep(UnitStep.LESSON_1))
        repo.reset()
        val state = current()
        assertEquals(0, state.xp)
        assertEquals(0, state.learnedCount)
        assertTrue(state.stepsDone.isEmpty())
    }

    private class FakeCourse(private val index: CourseIndex) : CourseRepository {
        override suspend fun index(): CourseIndex = index
        override suspend fun unit(id: String): CourseUnit = error("not used by these tests")
        override suspend fun alphabet(): Alphabet = error("not used by these tests")
        override suspend fun legend(): LegendPack = error("not used by these tests")
        override suspend fun trays(): TrayPack = error("not used by these tests")
        override suspend fun survival(): SurvivalPack = error("not used by these tests")
        override suspend fun methods(): MethodPack = error("not used by these tests")
    }

    private class FakeSettings : SettingsRepository {
        private val values = MutableStateFlow(AppSettings.Defaults)
        override val settings: Flow<AppSettings> get() = values
        override suspend fun update(transform: (AppSettings) -> AppSettings) {
            values.value = transform(values.value)
        }
    }
}
