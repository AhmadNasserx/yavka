package app.legenda.feature.field.logic

import app.legenda.core.engine.model.Node
import app.legenda.core.engine.model.Npc
import app.legenda.core.engine.model.Operation
import app.legenda.core.engine.model.Reply
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OperationGameTest {

    private fun reply(quality: String, next: String) = Reply("ru-$quality", "en-$quality", quality, "why $quality", next)

    private val operation = Operation(
        id = "op",
        title = "Test",
        setting = "Stairwell",
        brief = "Brief",
        npc = Npc("Neighbour", "Neighbour"),
        start = "n1",
        nodes = listOf(
            Node("n1", "npc-1", "en-1", listOf(reply("good", "n2"), reply("ok", "n2"), reply("bad", "n2"))),
            Node("n2", "npc-2", "en-2", listOf(reply("good", "END"), reply("ok", "END"), reply("bad", "END"))),
        ),
    )

    private fun indexOf(game: OperationGame, quality: String): Int =
        game.shownReplies().indexOfFirst { it.quality == quality }

    private val chain = Operation(
        id = "chain",
        title = "Chain",
        setting = "Stairwell",
        brief = "Brief",
        npc = Npc("Neighbour", "Neighbour"),
        start = "c1",
        nodes = listOf("c1" to "c2", "c2" to "c3", "c3" to "c4", "c4" to "END").map { (id, next) ->
            Node(id, "npc $id", "en $id", listOf(reply("good", next), reply("ok", next), reply("bad", next)))
        },
    )

    @Test
    fun startShowsTheFirstNpcLine() {
        val game = OperationGame.start("u", operation)
        assertEquals("n1", game.nodeId)
        assertEquals(100, game.cover)
        assertEquals(1, game.chat.size)
        assertTrue(game.chat.first().npc)
        assertTrue(game.isRunning)
    }

    @Test
    fun goodCostsNothingOkCostsTenAndBadCostsThirty() {
        val good = OperationGame.start("u", operation).choose(indexOf(OperationGame.start("u", operation), "good"))
        assertEquals(100, good.cover)
        val ok = OperationGame.start("u", operation).let { it.choose(indexOf(it, "ok")) }
        assertEquals(90, ok.cover)
        val bad = OperationGame.start("u", operation).let { it.choose(indexOf(it, "bad")) }
        assertEquals(70, bad.cover)
        assertEquals(CoverState.SOLID, bad.state)
    }

    @Test
    fun theMeterWordsChangeAtSeventyAndThirty() {
        assertEquals(CoverState.SOLID, CoverState.of(70))
        assertEquals(CoverState.THIN, CoverState.of(69))
        assertEquals(CoverState.THIN, CoverState.of(30))
        assertEquals(CoverState.BLOWN, CoverState.of(29))
    }

    @Test
    fun aSceneEndsAsBlownAtZeroAndNotBefore() {
        var game = OperationGame.start("u", chain)
        repeat(3) {
            game = game.choose(indexOf(game, "bad"))
            assertTrue(game.isRunning)
        }
        assertEquals(10, game.cover)
        assertEquals(CoverState.BLOWN, game.state)
        game = game.choose(indexOf(game, "bad"))
        assertEquals(SceneEnd.BLOWN, game.end)
        assertEquals(0, game.cover)
        assertNull(game.node)
        assertFalse(game.isRunning)
        assertEquals(game, game.choose(0))
    }

    @Test
    fun aCoverThatIsOnlyThinEndsThin() {
        var game = OperationGame.start("u", operation)
        game = game.choose(indexOf(game, "bad")) // 70
        game = game.choose(indexOf(game, "bad")) // 40 at END
        assertEquals(SceneEnd.THIN, game.end)
        assertEquals(40, game.cover)
    }

    @Test
    fun aMissingNodeIsTheEnd() {
        val broken = operation.copy(nodes = listOf(operation.nodes[0].copy(replies = listOf(reply("good", "nope")))))
        val game = OperationGame.start("u", broken).choose(0)
        assertEquals(SceneEnd.CLEAN, game.end)
    }

    @Test
    fun leaningInRevealsOnceAndIsCounted() {
        val game = OperationGame.start("u", operation)
        val revealed = game.leanIn()
        assertEquals(1, revealed.leanIns)
        assertEquals(revealed, revealed.leanIn())
        assertEquals(0, game.leanIns)
    }

    @Test
    fun repliesWithANewNodeAreInAStableOrder() {
        val game = OperationGame.start("u", operation)
        assertEquals(game.shownReplies(), game.shownReplies())
        assertEquals(setOf("good", "ok", "bad"), game.shownReplies().map { it.quality }.toSet())
    }

    @Test
    fun theLearnersLineCarriesItsTranslationAndFeedback() {
        val game = OperationGame.start("u", operation)
        val after = game.choose(indexOf(game, "ok"))
        val learner = after.chat.first { !it.npc }
        assertEquals("en-ok", learner.en)
        assertEquals(Quality.OK, learner.quality)
        assertEquals("why ok", learner.feedback)
        assertEquals("n2", after.nodeId)
    }

    @Test
    fun bestComboCountsGoodRepliesInARow() {
        var game = OperationGame.start("u", operation)
        game = game.choose(indexOf(game, "good"))
        game = game.choose(indexOf(game, "good"))
        assertEquals(2, game.bestCombo)
        assertEquals(2, game.good)
        assertEquals(2, game.replies)
    }

    @Test
    fun replyOrderIsAPermutationAndIsStable() {
        val order = ReplyOrder.of("s1u01", "n1", 3)
        assertEquals(listOf(0, 1, 2), order.sorted())
        assertEquals(order, ReplyOrder.of("s1u01", "n1", 3))
    }

    @Test
    fun qualityWordsParseAndUnknownIsTreatedAsBad() {
        assertEquals(Quality.GOOD, Quality.of("good"))
        assertEquals(Quality.OK, Quality.of("OK"))
        assertEquals(Quality.BAD, Quality.of("bad"))
        assertEquals(Quality.BAD, Quality.of("mystery"))
    }
}
