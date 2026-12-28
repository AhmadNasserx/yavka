package app.legenda.feature.field

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import app.legenda.core.design.Lg
import app.legenda.core.design.LgColors
import app.legenda.core.design.Waveform

private val RadioHeight = 176.dp

/** A flat radio set in the matchbox print style: solid offset edge, three inks, a dial window with the waveform. */
@Composable
fun RadioSet(playing: Boolean, modifier: Modifier = Modifier, body: Color = Lg.colors.primary) {
    val colors = Lg.colors
    BoxWithConstraints(modifier = modifier.fillMaxWidth().height(RadioHeight)) {
        val width = maxWidth
        val height = maxHeight
        Canvas(Modifier.matchParentSize()) { drawRadioBody(colors, playing, body) }
        Waveform(
            level = 0.7f,
            active = playing,
            modifier = Modifier
                .offset(x = width * WINDOW_LEFT, y = height * WINDOW_TOP)
                .size(width = width * WINDOW_WIDTH, height = height * WINDOW_HEIGHT),
        )
    }
}

private const val WINDOW_LEFT = 0.10f
private const val WINDOW_TOP = 0.26f
private const val WINDOW_WIDTH = 0.56f
private const val WINDOW_HEIGHT = 0.36f

private fun DrawScope.drawRadioBody(colors: LgColors, playing: Boolean, body: Color) {
    val w = size.width
    val h = size.height
    val edge = 5.dp.toPx()
    val corner = CornerRadius(6.dp.toPx())
    val bodyTop = h * 0.16f
    val bodyHeight = h * 0.80f
    val bodyLeft = w * 0.03f
    val bodyWidth = w * 0.94f

    drawLine(
        color = colors.ink,
        start = Offset(w * 0.80f, bodyTop),
        end = Offset(w * 0.92f, h * 0.03f),
        strokeWidth = 3.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawRoundRect(colors.ink, Offset(bodyLeft, bodyTop + edge), Size(bodyWidth, bodyHeight), corner)
    drawRoundRect(body, Offset(bodyLeft, bodyTop), Size(bodyWidth, bodyHeight), corner)

    val windowLeft = w * WINDOW_LEFT
    val windowTop = h * WINDOW_TOP
    val windowWidth = w * WINDOW_WIDTH
    val windowHeight = h * WINDOW_HEIGHT
    drawRoundRect(colors.surface, Offset(windowLeft, windowTop), Size(windowWidth, windowHeight), CornerRadius(4.dp.toPx()))
    drawRoundRect(
        color = colors.ink,
        topLeft = Offset(windowLeft, windowTop),
        size = Size(windowWidth, windowHeight),
        cornerRadius = CornerRadius(4.dp.toPx()),
        style = Stroke(width = 2.dp.toPx()),
    )

    val knobRadius = minOf(h * 0.09f, w * 0.045f)
    val knobY = h * 0.36f
    listOf(w * 0.76f, w * 0.87f).forEach { x ->
        drawCircle(colors.ink, knobRadius, Offset(x, knobY + edge / 2f))
        drawCircle(colors.mustard, knobRadius, Offset(x, knobY))
    }

    val lamp = if (playing) colors.mustard else colors.primarySoft
    drawCircle(lamp, 5.dp.toPx(), Offset(w * 0.92f, h * 0.03f + 5.dp.toPx()))

    val dot = 2.4.dp.toPx()
    for (row in 0 until GRILLE_ROWS) {
        for (column in 0 until GRILLE_COLUMNS) {
            val x = w * 0.68f + column * (w * 0.06f)
            val y = h * 0.66f + row * (h * 0.10f)
            drawCircle(colors.mustard, dot, Offset(x, y))
        }
    }
}

private const val GRILLE_ROWS = 3
private const val GRILLE_COLUMNS = 5
