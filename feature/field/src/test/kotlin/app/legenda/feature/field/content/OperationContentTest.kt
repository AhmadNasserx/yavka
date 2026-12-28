package app.legenda.feature.field.content

import app.legenda.feature.field.logic.OperationGame
import app.legenda.feature.field.logic.Quality
import app.legenda.feature.field.logic.SceneEnd
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OperationContentTest {

    private val units = CourseContentFiles.units()

    @Test
    fun everyUnitHasSixOrSevenNodesWithOneReplyOfEachQuality() {
        assertEquals(48, units.size)
        for (unit in units) {
            assertTrue("${unit.id} node count", unit.operation.nodes.size in 6..7)
            for (node in unit.operation.nodes) {
                val qualities = node.replies.map { Quality.of(it.quality) }.sortedBy { it.name }
                assertEquals("${unit.id} ${node.id} qualities", listOf(Quality.BAD, Quality.GOOD, Quality.OK), qualities)
            }
        }
    }

    @Test
    fun everyNextIsAnExistingNodeOrTheEnd() {
        for (unit in units) {
            val ids = unit.operation.nodes.map { it.id }.toSet()
            assertTrue("${unit.id} start exists", unit.operation.start in ids)
            for (node in unit.operation.nodes) {
                for (reply in node.replies) {
                    assertTrue("${unit.id} ${node.id} -> ${reply.next}", reply.next == OperationGame.END || reply.next in ids)
                }
            }
        }
    }

    @Test
    fun everyNodeIsReachableFromTheStart() {
        for (unit in units) {
            val nodes = unit.operation.nodes.associateBy { it.id }
            val seen = mutableSetOf<String>()
            val pending = ArrayDeque(listOf(unit.operation.start))
            while (pending.isNotEmpty()) {
                val id = pending.removeFirst()
                if (!seen.add(id)) continue
                nodes.getValue(id).replies.forEach { if (it.next != OperationGame.END) pending.add(it.next) }
            }
            assertEquals("${unit.id} unreachable nodes", nodes.keys, seen)
        }
    }

    @Test
    fun choosingTheGoodReplyEverywhereEndsCleanWithTheCoverWhole() {
        for (unit in units) {
            var game = OperationGame.start(unit.id, unit.operation)
            var steps = 0
            while (game.isRunning) {
                val index = game.shownReplies().indexOfFirst { Quality.of(it.quality) == Quality.GOOD }
                assertTrue("${unit.id} has no good reply", index >= 0)
                game = game.choose(index)
                steps++
                assertTrue("${unit.id} did not end", steps < 20)
            }
            assertEquals("${unit.id} end", SceneEnd.CLEAN, game.end)
            assertEquals("${unit.id} cover", OperationGame.START_COVER, game.cover)
            assertEquals("${unit.id} replies", steps, game.replies)
            assertEquals(steps, game.good)
        }
    }

    @Test
    fun everyShownReplyCanBeChosenAndKeepsTheSceneGoing() {
        for (unit in units) {
            val first = OperationGame.start(unit.id, unit.operation)
            val node = checkNotNull(first.node)
            for (index in node.replies.indices) {
                assertTrue("${unit.id} choice $index", first.choose(index).replies == 1)
            }
        }
    }

    @Test
    fun everyInterceptQuestionHasThreeChoicesAndAValidAnswer() {
        for (unit in units) {
            assertEquals("${unit.id} question count", 3, unit.intercept.questions.size)
            for (question in unit.intercept.questions) {
                assertEquals("${unit.id} choices", 3, question.choices.size)
                assertTrue("${unit.id} answer index", question.answer in question.choices.indices)
            }
        }
    }
}
