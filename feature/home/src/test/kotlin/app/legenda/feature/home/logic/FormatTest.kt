package app.legenda.feature.home.logic

import app.legenda.core.engine.progress.Ranks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatTest {
    @Test
    fun reviewMinutesAreAnHonestEstimate() {
        assertEquals(0, Format.reviewMinutes(0))
        assertEquals(1, Format.reviewMinutes(1))
        assertEquals(3, Format.reviewMinutes(14))
        assertEquals(2, Format.reviewMinutes(10))
    }

    @Test
    fun fadingLineReadsNaturally() {
        assertEquals("14 words are fading. 3 minutes.", Format.fadingLine(14))
        assertEquals("1 word is fading. 1 minute.", Format.fadingLine(1))
    }

    @Test
    fun tiltStaysWithinTwoDegreesAndIsStable() {
        repeat(20) { i ->
            val tilt = Format.tiltDegrees("s1u%02d".format(i))
            assertTrue(tilt >= -2f && tilt <= 2f)
        }
        assertEquals(Format.tiltDegrees("s1u03"), Format.tiltDegrees("s1u03"))
    }

    @Test
    fun hourLabelHasTwoDigits() {
        assertEquals("07:00", Format.hour(7))
        assertEquals("19:00", Format.hour(19))
    }

    @Test
    fun rankProgressIsClampedAndRelative() {
        val courier = Ranks.all[1]
        val observer = Ranks.all[2]
        assertEquals(0f, Format.rankFraction(150, courier, observer), 0.001f)
        assertEquals(0.5f, Format.rankFraction(325, courier, observer), 0.001f)
        assertEquals(1f, Format.rankFraction(40_000, Ranks.all[9], null), 0.001f)
    }

    @Test
    fun levelLineIsHonestAboutWhatIsWorked() {
        assertEquals("Working through A2, ILR 1+", Format.levelLine("A2", "1+", learned = 30))
        assertEquals("Not started. The course begins at A1, ILR 0+ to 1.", Format.levelLine(null, null, 0))
    }
}
