package app.legenda.feature.games.station

import app.legenda.core.engine.text.RuNumbers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class StationNumbersTest {

    @Test
    fun levelsOneToSixHaveOneKindEachAndLaterLevelsMixAll() {
        assertEquals(NumberKind.UNDER_TEN, StationNumbers.kindFor(1, Random(1)))
        assertEquals(NumberKind.UNDER_TWENTY, StationNumbers.kindFor(2, Random(1)))
        assertEquals(NumberKind.UNDER_HUNDRED, StationNumbers.kindFor(3, Random(1)))
        assertEquals(NumberKind.UNDER_THOUSAND, StationNumbers.kindFor(4, Random(1)))
        assertEquals(NumberKind.PHONE, StationNumbers.kindFor(5, Random(1)))
        assertEquals(NumberKind.YEARS, StationNumbers.kindFor(6, Random(1)))
        val random = Random(2)
        val seen = (1..400).map { StationNumbers.kindFor(9, random) }.toSet()
        assertEquals(NumberKind.entries.toSet(), seen)
    }

    @Test
    fun rangesStayInsideTheirLevel() {
        val random = Random(3)
        repeat(300) {
            assertTrue(StationNumbers.make(NumberKind.UNDER_TEN, 1, random).answer.toInt() in 0..10)
            assertTrue(StationNumbers.make(NumberKind.UNDER_TWENTY, 2, random).answer.toInt() in 0..20)
            assertTrue(StationNumbers.make(NumberKind.UNDER_HUNDRED, 3, random).answer.toInt() in 0..100)
            assertTrue(StationNumbers.make(NumberKind.UNDER_THOUSAND, 4, random).answer.toInt() in 0..1000)
            val year = StationNumbers.make(NumberKind.YEARS, 6, random).answer.toInt()
            assertTrue("year $year", year in StationNumbers.YEAR_FIRST..StationNumbers.YEAR_LAST)
        }
    }

    @Test
    fun yearsAreReadAsPlainCardinals() {
        val round = StationNumbers.make(NumberKind.YEARS, 6, Random(4))
        assertEquals(RuNumbers.words(round.answer.toInt()), round.spoken)
        assertEquals(RuNumbers.words(round.answer.toInt()), round.words)
        assertEquals("ты́сяча девятьсо́т", RuNumbers.words(1900))
    }

    @Test
    fun phonePairsAreSixDigitsSpacedInPairs() {
        val random = Random(5)
        repeat(200) {
            val round = StationNumbers.make(NumberKind.PHONE, 5, random)
            assertEquals(6, round.answer.length)
            assertTrue(round.answer.all { it.isDigit() })
            assertTrue(Regex("\\d\\d \\d\\d \\d\\d").matches(round.shown))
            assertEquals(round.answer, round.shown.replace(" ", ""))
        }
    }

    @Test
    fun aLeadingZeroInAPairIsReadAsNoughtAndTheDigit() {
        assertEquals("ноль " + RuNumbers.words(5), StationNumbers.pairWords(5))
        assertEquals("ноль ноль", StationNumbers.pairWords(0))
        assertEquals(RuNumbers.words(10), StationNumbers.pairWords(10))
        assertEquals(RuNumbers.words(24), StationNumbers.pairWords(24))
        assertEquals("ноль пять", app.legenda.core.engine.text.Ru.strip(StationNumbers.pairWords(5)))
    }

    @Test
    fun phoneRoundsSpeakEachPairWithItsLeadingZeroReading() {
        val random = Random(6)
        repeat(200) {
            val round = StationNumbers.make(NumberKind.PHONE, 5, random)
            val pairs = round.shown.split(" ").map { it.toInt() }
            assertEquals(pairs.joinToString(", ") { StationNumbers.pairWords(it) }, round.spoken)
        }
    }

    @Test
    fun rightAnswersMatchTheNumberNotTheTypedZeros() {
        val seven = StationNumbers.make(NumberKind.UNDER_TEN, 1, Random(0)).copy(answer = "7")
        assertTrue(StationNumbers.matches(seven, "7"))
        assertTrue(StationNumbers.matches(seven, "07"))
        assertFalse(StationNumbers.matches(seven, "8"))
        assertFalse(StationNumbers.matches(seven, ""))
        assertFalse(StationNumbers.matches(seven, "7x"))
        assertFalse(StationNumbers.matches(seven, "1234567"))
    }

    @Test
    fun zeroIsZeroAndAnEmptyAnswerIsNotZero() {
        val zero = StationNumbers.make(NumberKind.UNDER_TEN, 1, Random(0)).copy(answer = "0")
        assertTrue(StationNumbers.matches(zero, "0"))
        assertTrue(StationNumbers.matches(zero, "00"))
        assertFalse(StationNumbers.matches(zero, ""))
    }

    @Test
    fun phoneNeedsAllSixDigits() {
        val phone = StationNumbers.make(NumberKind.PHONE, 5, Random(0)).copy(answer = "240571", shown = "24 05 71")
        assertTrue(StationNumbers.matches(phone, "240571"))
        assertFalse(StationNumbers.matches(phone, "24057"))
        assertFalse(StationNumbers.matches(phone, "2405710"))
    }

    @Test
    fun speedAndStaticRiseWithTheLevelAndStayWithinTheCaps() {
        assertEquals(0f, StationNumbers.static(1), 0f)
        assertEquals(1.05f, StationNumbers.rate(6), 1e-6f)
        assertEquals(0.15f, StationNumbers.static(7), 1e-6f)
        assertEquals(1.08f, StationNumbers.rate(7), 1e-6f)
        (1..60).forEach { level ->
            assertTrue("rate at $level", StationNumbers.rate(level) <= 1.15f + 1e-6f)
            assertTrue("static at $level", StationNumbers.static(level) <= 0.6f + 1e-6f)
        }
        assertEquals(1.15f, StationNumbers.rate(30), 1e-6f)
        assertEquals(0.6f, StationNumbers.static(30), 1e-6f)
    }

    @Test
    fun levelNamesMatchTheLevelCard() {
        assertEquals("0 to 10", StationNumbers.levelName(1))
        assertEquals("Phone numbers", StationNumbers.levelName(5))
        assertEquals("Big numbers", StationNumbers.levelName(6))
        assertEquals("Mixed", StationNumbers.levelName(9))
    }
}
