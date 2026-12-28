package app.legenda.feature.games

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import app.legenda.core.design.Lg

/** The station's radio in flat print colours: a black set with a dial, a grille and two gold knobs. */
@Composable
fun StationRadio(modifier: Modifier = Modifier) {
    val colors = Lg.colors
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val corner = CornerRadius(6.dp.toPx())
        val bodyTop = h * 0.28f
        val bodyH = h * 0.66f
        val bodyLeft = w * 0.06f
        val bodyW = w * 0.88f

        drawLine(
            color = colors.ink,
            start = Offset(w * 0.72f, bodyTop),
            end = Offset(w * 0.88f, h * 0.02f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawRoundRect(
            color = colors.primaryEdge,
            topLeft = Offset(bodyLeft, bodyTop + 6.dp.toPx()),
            size = Size(bodyW, bodyH),
            cornerRadius = corner,
        )
        drawRoundRect(
            color = colors.primary,
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = corner,
        )
        drawGrille(w * 0.11f, bodyTop + bodyH * 0.2f, w * 0.38f, bodyH * 0.55f, colors.primaryEdge)
        drawRoundRect(
            color = colors.raised,
            topLeft = Offset(w * 0.54f, bodyTop + bodyH * 0.14f),
            size = Size(w * 0.36f, bodyH * 0.34f),
            cornerRadius = CornerRadius(3.dp.toPx()),
        )
        for (tick in 0..4) {
            val x = w * 0.58f + tick * w * 0.07f
            drawLine(
                color = colors.inkMuted,
                start = Offset(x, bodyTop + bodyH * 0.2f),
                end = Offset(x, bodyTop + bodyH * 0.28f),
                strokeWidth = 1.5.dp.toPx(),
            )
        }
        drawLine(
            color = colors.mustard,
            start = Offset(w * 0.71f, bodyTop + bodyH * 0.14f + 4.dp.toPx()),
            end = Offset(w * 0.71f, bodyTop + bodyH * 0.44f),
            strokeWidth = 3.dp.toPx(),
        )
        knob(Offset(w * 0.64f, bodyTop + bodyH * 0.74f), colors.mustard, colors.mustardEdge)
        knob(Offset(w * 0.82f, bodyTop + bodyH * 0.74f), colors.mustard, colors.mustardEdge)
    }
}

private fun DrawScope.drawGrille(left: Float, top: Float, width: Float, height: Float, color: Color) {
    val bar = 4.dp.toPx()
    val rows = 5
    val gap = (height - rows * bar) / (rows - 1)
    for (row in 0 until rows) {
        val y = top + row * (bar + gap)
        drawRoundRect(
            color = color,
            topLeft = Offset(left, y),
            size = Size(width, bar),
            cornerRadius = CornerRadius(bar / 2f),
        )
    }
}

private fun DrawScope.knob(center: Offset, face: Color, edge: Color) {
    drawCircle(color = edge, radius = 11.dp.toPx(), center = center + Offset(0f, 3.dp.toPx()))
    drawCircle(color = face, radius = 11.dp.toPx(), center = center)
    drawCircle(color = edge, radius = 3.dp.toPx(), center = center)
}

/** Kim's tray in the same print style: a mustard tray with three flat objects on it. */
@Composable
fun TrayIllustration(modifier: Modifier = Modifier) {
    val colors = Lg.colors
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val corner = CornerRadius(8.dp.toPx())
        val top = h * 0.38f
        val trayH = h * 0.5f
        drawRoundRect(
            color = colors.mustardEdge,
            topLeft = Offset(w * 0.06f, top + 6.dp.toPx()),
            size = Size(w * 0.88f, trayH),
            cornerRadius = corner,
        )
        drawRoundRect(
            color = colors.mustardSoft,
            topLeft = Offset(w * 0.06f, top),
            size = Size(w * 0.88f, trayH),
            cornerRadius = corner,
        )
        drawCircle(color = colors.primary, radius = h * 0.12f, center = Offset(w * 0.25f, top - h * 0.02f))
        drawRoundRect(
            color = colors.red,
            topLeft = Offset(w * 0.46f, top - h * 0.14f),
            size = Size(h * 0.22f, h * 0.22f),
            cornerRadius = CornerRadius(3.dp.toPx()),
        )
        drawCircle(color = colors.surface, radius = h * 0.09f, center = Offset(w * 0.78f, top - h * 0.06f))
    }
}
