package app.legenda.core.data.logic

import app.legenda.core.engine.model.CourseIndex
import app.legenda.core.engine.model.Stage
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.model.UnitSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoursePathTest {

    private val index = CourseIndex(
        stages = listOf(
            stage(1, "s1u01", "s1u02"),
            stage(2, "s2u01", "s2u02"),
        ),
        words = emptyList(),
    )

    private fun stage(number: Int, vararg unitIds: String) = Stage(
        number = number,
        title = "Stage $number",
        titleRu = "Этап $number",
        cefr = "A1",
        ilr = "1",
        units = unitIds.mapIndexed { i, id ->
            UnitSummary(id, number, i + 1, id, id, "goal")
        },
    )

    private fun finished(vararg ids: String): Map<String, Set<UnitStep>> =
        ids.associateWith { UnitStep.entries.toSet() }

    @Test
    fun freshCourseStartsAtFirstLesson() {
        assertEquals("s1u01" to UnitStep.LESSON_1, CoursePath.current(index, 1, emptyMap()))
    }

    @Test
    fun onlyFirstUnitOfStageIsUnlockedAtStart() {
        val ids = CoursePath.unlockedUnits(index, 1, emptyMap()).map { it.id }
        assertEquals(listOf("s1u01"), ids)
    }

    @Test
    fun finishingAUnitUnlocksTheNextInStage() {
        val ids = CoursePath.unlockedUnits(index, 1, finished("s1u01")).map { it.id }
        assertEquals(listOf("s1u01", "s1u02"), ids)
    }

    @Test
    fun partlyDoneUnitKeepsItsNextStepAsCurrent() {
        val steps = mapOf("s1u01" to setOf(UnitStep.LESSON_1, UnitStep.LESSON_2))
        assertEquals("s1u01" to UnitStep.LESSON_3, CoursePath.current(index, 1, steps))
    }

    @Test
    fun currentMovesToNextUnitWhenTheFirstIsDone() {
        assertEquals("s1u02" to UnitStep.LESSON_1, CoursePath.current(index, 1, finished("s1u01")))
    }

    @Test
    fun everythingUnlockedFinishedPointsAtLastUnlockedOperation() {
        val done = finished("s1u01", "s1u02")
        assertEquals("s1u02" to UnitStep.OPERATION, CoursePath.current(index, 1, done))
    }

    @Test
    fun stageUnlockOpensFirstUnitOfNextStageWithoutFinishingTheLast() {
        val ids = CoursePath.unlockedUnits(index, 2, finished("s1u01")).map { it.id }
        assertEquals(listOf("s1u01", "s1u02", "s2u01"), ids)
    }

    @Test
    fun laterStagesStayLockedBelowUnlockedStage() {
        val ids = CoursePath.unlockedUnits(index, 1, emptyMap()).map { it.id }
        assertFalse(ids.contains("s2u01"))
    }

    @Test
    fun stageCompleteOnlyWhenEveryUnitFinished() {
        val stage1 = index.stages.first()
        assertFalse(CoursePath.stageComplete(stage1, finished("s1u01")))
        assertTrue(CoursePath.stageComplete(stage1, finished("s1u01", "s1u02")))
    }

    @Test
    fun partialStepsDoNotCountAsFinished() {
        val almost = UnitStep.entries.dropLast(1).toSet()
        assertFalse(CoursePath.isFinished(almost))
        assertFalse(CoursePath.isFinished(null))
        assertTrue(CoursePath.isFinished(UnitStep.entries.toSet()))
    }

    @Test
    fun maxStageReadsTheHighestStageNumber() {
        assertEquals(2, CoursePath.maxStage(index))
        assertEquals(1, CoursePath.maxStage(CourseIndex(emptyList(), emptyList())))
    }
}
