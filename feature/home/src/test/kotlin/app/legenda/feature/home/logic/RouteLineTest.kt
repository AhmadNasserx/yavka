package app.legenda.feature.home.logic

import app.legenda.core.engine.model.UnitStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteLineTest {
    private fun build(
        unlocked: Int = 1,
        done: Map<String, Set<UnitStep>> = emptyMap(),
        cipher: Set<String> = emptySet(),
        skipped: Boolean = false,
    ) = RouteLineBuilder.build(fixtureIndex, unlocked, done, cipher, cipherTotal = 6, cipherSkipped = skipped)

    private fun station(line: RouteLine, id: String) = line.items.filterIsInstance<LineItem.UnitStation>()
        .first { it.unit.id == id }

    @Test
    fun newLearnerStartsWithTheCipherAsCurrentStation() {
        val line = build()
        assertEquals("cipher", line.currentKey)
        assertTrue(line.items.first() is LineItem.CipherStation)
        assertTrue((line.items.first() as LineItem.CipherStation).current)
        assertEquals(UnitStatus.OPEN, station(line, "s1u01").status)
    }

    @Test
    fun skippedCipherLetsTheFirstUnitBecomeCurrent() {
        val line = build(skipped = true)
        assertEquals("s1u01", line.currentKey)
        assertEquals(UnitStatus.CURRENT, station(line, "s1u01").status)
        assertEquals(StopState.CURRENT, station(line, "s1u01").stops.first().state)
        assertEquals(StopState.LOCKED, station(line, "s1u01").stops[1].state)
    }

    @Test
    fun cipherStaysAsStationZeroWhileGroupsRemain() {
        val line = build(cipher = setOf("g1", "g2"))
        val cipher = line.items.first() as LineItem.CipherStation
        assertEquals(2, cipher.done)
        assertFalse(cipher.current)
        assertEquals("s1u01", line.currentKey)
    }

    @Test
    fun cipherDisappearsWhenAllGroupsAreDone() {
        val line = build(cipher = (1..6).map { "g$it" }.toSet())
        assertTrue(line.items.none { it is LineItem.CipherStation })
    }

    @Test
    fun examEndsTheNewestOpenStageOnly() {
        val line = build(unlocked = 1)
        assertTrue(line.items.any { it is LineItem.ExamStation && it.stage == 1 })
        assertTrue(line.items.none { it is LineItem.ExamStation && it.stage == 2 })
        val stage2 = build(unlocked = 2)
        assertTrue(stage2.items.none { it is LineItem.ExamStation && it.stage == 1 })
        assertTrue(stage2.items.any { it is LineItem.ExamStation && it.stage == 2 })
    }

    @Test
    fun examBecomesCurrentWhenEveryOpenUnitIsFinished() {
        val done = mapOf("s1u01" to all(), "s1u02" to all(), "s1u03" to all())
        val line = build(unlocked = 1, done = done, skipped = true, cipher = (1..6).map { "g$it" }.toSet())
        assertEquals("exam-1", line.currentKey)
        assertTrue(line.items.filterIsInstance<LineItem.ExamStation>().single().current)
    }

    @Test
    fun finishedStageOpensTheNextAndMovesOn() {
        val done = mapOf("s1u01" to all(), "s1u02" to all(), "s1u03" to all())
        val line = build(unlocked = 2, done = done, skipped = true, cipher = (1..6).map { "g$it" }.toSet())
        assertEquals("s2u01", line.currentKey)
        assertFalse(line.items.filterIsInstance<LineItem.StageHeader>().first { it.stage.number == 2 }.locked)
    }

    @Test
    fun lockedStageHeaderSaysWhatOpensIt() {
        val header = build().items.filterIsInstance<LineItem.StageHeader>().first { it.stage.number == 2 }
        assertTrue(header.locked)
        assertEquals("Opens when Arrival is finished or its crossing is passed.", header.opensAfter)
    }

    @Test
    fun finishedUnitHasNoCurrentStop() {
        val line = build(unlocked = 1, done = mapOf("s1u01" to all()), skipped = true)
        val finished = station(line, "s1u01")
        assertEquals(UnitStatus.FINISHED, finished.status)
        assertTrue(finished.stops.all { it.state == StopState.DONE })
        assertNull(finished.lockedReason)
    }
}
