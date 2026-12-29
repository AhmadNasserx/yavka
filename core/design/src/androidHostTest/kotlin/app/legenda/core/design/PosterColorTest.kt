package app.legenda.core.design

import org.junit.Assert.assertEquals
import org.junit.Test

class PosterColorTest {

    private val hueTolerance = 0.5f
    private val tolerance = 0.005f

    @Test
    fun primaries_have_their_hue() {
        assertEquals(0f, colorToHsv(0xFFFF0000.toInt())[0], hueTolerance)
        assertEquals(120f, colorToHsv(0xFF00FF00.toInt())[0], hueTolerance)
        assertEquals(240f, colorToHsv(0xFF0000FF.toInt())[0], hueTolerance)
    }

    @Test
    fun pure_red_is_fully_saturated_and_bright() {
        val hsv = colorToHsv(0xFFFF0000.toInt())
        assertEquals(1f, hsv[1], tolerance)
        assertEquals(1f, hsv[2], tolerance)
    }

    @Test
    fun white_has_no_saturation_and_full_value() {
        val hsv = colorToHsv(0xFFFFFFFF.toInt())
        assertEquals(0f, hsv[0], hueTolerance)
        assertEquals(0f, hsv[1], tolerance)
        assertEquals(1f, hsv[2], tolerance)
    }

    @Test
    fun black_has_no_saturation_and_no_value() {
        val hsv = colorToHsv(0xFF000000.toInt())
        assertEquals(0f, hsv[0], hueTolerance)
        assertEquals(0f, hsv[1], tolerance)
        assertEquals(0f, hsv[2], tolerance)
    }

    @Test
    fun palette_red_matches_the_formula() {
        // r = 203/255, g = 53/255, b = 29/255; max = r, delta = 174/255
        // value = 203/255 = 0.796078, saturation = 174/203 = 0.857143
        // hue = 60 * (53 - 29) / 174 = 8.2759
        val hsv = colorToHsv(0xFFCB351D.toInt())
        assertEquals(8.2759f, hsv[0], hueTolerance)
        assertEquals(0.857143f, hsv[1], tolerance)
        assertEquals(0.796078f, hsv[2], tolerance)
    }

    @Test
    fun palette_mustard_matches_the_formula() {
        // r = 242/255, g = 181/255, b = 29/255; max = r, delta = 213/255
        // value = 242/255 = 0.949020, saturation = 213/242 = 0.880165
        // hue = 60 * (181 - 29) / 213 = 42.8169
        val hsv = colorToHsv(0xFFF2B51D.toInt())
        assertEquals(42.8169f, hsv[0], hueTolerance)
        assertEquals(0.880165f, hsv[1], tolerance)
        assertEquals(0.949020f, hsv[2], tolerance)
    }
}
