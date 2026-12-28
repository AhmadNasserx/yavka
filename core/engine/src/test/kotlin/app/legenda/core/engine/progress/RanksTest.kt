package app.legenda.core.engine.progress

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RanksTest {

    @Test
    fun ranksAreInOrderAndStartAtRecruit() {
        assertEquals(10, Ranks.all.size)
        assertEquals(Ranks.all.sortedBy { it.minXp }, Ranks.all)
        assertEquals(Ranks.all.indices.toList(), Ranks.all.map { it.index })
        assertEquals("Recruit", Ranks.all.first().title)
        assertEquals(0, Ranks.all.first().minXp)
    }

    @Test
    fun rankChangesAtEachThreshold() {
        assertEquals("Recruit", Ranks.of(0).title)
        assertEquals("Recruit", Ranks.of(149).title)
        assertEquals("Courier", Ranks.of(150).title)
        assertEquals("Legend", Ranks.of(40_000).title)
        assertEquals("Legend", Ranks.of(1_000_000).title)
        assertEquals("Recruit", Ranks.of(-5).title)
    }

    @Test
    fun nextRankIsTheFirstAboveTheXp() {
        assertEquals("Courier", Ranks.next(149)?.title)
        assertEquals("Observer", Ranks.next(150)?.title)
        assertNull(Ranks.next(40_000))
    }
}
