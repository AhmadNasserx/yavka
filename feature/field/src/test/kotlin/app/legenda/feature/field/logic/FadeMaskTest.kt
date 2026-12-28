package app.legenda.feature.field.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FadeMaskTest {

    private val line = "Мы собрали́сь здесь по слу́чаю юбиле́я."
    private val seed = FadeMask.seed("i14", 3)

    @Test
    fun aPassHidesAboutAThirdThenTwoThirdsThenAllButInitials() {
        assertEquals(2, FadeMask.hiddenCount(6, 1))
        assertEquals(4, FadeMask.hiddenCount(6, 2))
        assertEquals(6, FadeMask.hiddenCount(6, 3))
        assertEquals(0, FadeMask.hiddenCount(0, 1))
    }

    @Test
    fun theSameLineAndPassAlwaysGiveTheSameText() {
        for (pass in 1..3) {
            assertEquals(FadeMask.masked(line, pass, seed), FadeMask.masked(line, pass, seed))
        }
    }

    @Test
    fun laterPassesHideAtLeastWhatEarlierPassesHid() {
        val first = FadeMask.masked(line, 1, seed).split(" ")
        val second = FadeMask.masked(line, 2, seed).split(" ")
        first.zip(second).forEach { (a, b) ->
            if (a.contains('_')) assertTrue("'$b' should still hide what '$a' hid", b.contains('_'))
        }
    }

    @Test
    fun punctuationAndSpacingSurviveEveryPass() {
        for (pass in 1..3) {
            val masked = FadeMask.masked(line, pass, seed)
            assertTrue(masked.endsWith("."))
            assertEquals(line.count { it == ' ' }, masked.count { it == ' ' })
            assertFalse(masked.contains("  "))
        }
    }

    @Test
    fun theThirdPassKeepsOnlyTheFirstLetterOfEachWord() {
        val masked = FadeMask.masked("Меня́ зову́т А́нна.", 3, seed)
        assertEquals("М___ з____ А___.", masked)
    }

    @Test
    fun aWordThatIsNotHiddenKeepsItsStressMark() {
        assertEquals("да́", FadeMask.masked("да́", 1, seed))
    }

    @Test
    fun seedsDifferByLineAndIsland() {
        assertNotEquals(FadeMask.seed("i14", 3), FadeMask.seed("i14", 4))
        assertNotEquals(FadeMask.seed("i14", 3), FadeMask.seed("i13", 3))
    }

    @Test
    fun piecesCoverTheLineAndHideTheSameWordsAsTheMask() {
        for (pass in 1..3) {
            val pieces = FadeMask.pieces(line, pass, seed)
            assertEquals(line, pieces.joinToString("") { it.text })
            val hiddenWords = pieces.count { it.kind == FadeMask.Kind.HIDDEN }
            val masked = FadeMask.masked(line, pass, seed)
            assertEquals(masked.count { it == '_' } > 0, hiddenWords > 0 || pass == 3)
        }
    }

    @Test
    fun aLineWithoutWordsIsUnchanged() {
        assertEquals("...", FadeMask.masked("...", 2, seed))
    }
}
