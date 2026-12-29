package app.legenda.feature.session

import org.junit.Assert.assertArrayEquals
import org.junit.Test

class TableWidthsTest {

    @Test
    fun fitsAndSharesExtraWidthWithTheRemainderInTheLastColumn() {
        assertArrayEquals(
            intArrayOf(113, 113, 114),
            tableWidths(natural = intArrayOf(100, 100, 100), minimum = intArrayOf(50, 50, 50), availablePx = 340),
        )
    }

    @Test
    fun minimumLiftsAColumnAboveItsNaturalWidthBeforeExtraIsShared() {
        assertArrayEquals(
            intArrayOf(225, 175),
            tableWidths(natural = intArrayOf(100, 100), minimum = intArrayOf(150, 20), availablePx = 400),
        )
    }

    @Test
    fun shrinksEqualColumnsToTheExactWidth() {
        assertArrayEquals(
            intArrayOf(150, 150),
            tableWidths(natural = intArrayOf(200, 200), minimum = intArrayOf(50, 50), availablePx = 300),
        )
    }

    @Test
    fun shrinksInProportionToSlack() {
        assertArrayEquals(
            intArrayOf(125, 75),
            tableWidths(natural = intArrayOf(200, 100), minimum = intArrayOf(50, 50), availablePx = 200),
        )
    }

    @Test
    fun neverShrinksAColumnBelowItsMinimum() {
        assertArrayEquals(
            intArrayOf(158, 92, 50),
            tableWidths(
                natural = intArrayOf(200, 100, 100),
                minimum = intArrayOf(150, 90, 40),
                availablePx = 300,
            ),
        )
    }

    @Test
    fun minimumsThatExactlyFillTheWidthAreUsedAsTheWidths() {
        assertArrayEquals(
            intArrayOf(160, 140),
            tableWidths(natural = intArrayOf(200, 200), minimum = intArrayOf(160, 140), availablePx = 300),
        )
    }

    @Test
    fun overflowsOnlyWhenTheMinimumsAloneAreWiderThanTheWidth() {
        assertArrayEquals(
            intArrayOf(160, 150),
            tableWidths(natural = intArrayOf(200, 200), minimum = intArrayOf(160, 150), availablePx = 300),
        )
    }

    @Test
    fun roundsShrinkSoTheWidthsSumExactlyAndStayWithinOnePixel() {
        assertArrayEquals(
            intArrayOf(66, 67, 67),
            tableWidths(natural = intArrayOf(100, 100, 100), minimum = intArrayOf(0, 0, 0), availablePx = 200),
        )
    }

    @Test
    fun singleColumnFillsTheWidthInBothDirections() {
        assertArrayEquals(
            intArrayOf(120),
            tableWidths(natural = intArrayOf(200), minimum = intArrayOf(50), availablePx = 120),
        )
        assertArrayEquals(
            intArrayOf(120),
            tableWidths(natural = intArrayOf(60), minimum = intArrayOf(20), availablePx = 120),
        )
    }
}
