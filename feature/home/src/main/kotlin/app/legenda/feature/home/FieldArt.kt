package app.legenda.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.clearAndSetSemantics
import app.legenda.feature.home.logic.FieldPanel

/**
 * A flat picture in the matchbox print style, one per panel, drawn on a 100 unit square. The colours
 * are fixed printing inks because the poster under them keeps its colour in both themes. Decorative.
 */
@Composable
fun FieldArt(panel: FieldPanel, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.clearAndSetSemantics {}) {
        val unit = size.minDimension / GRID
        withTransform({ scale(unit, unit, Offset.Zero) }) {
            when (panel) {
                FieldPanel.NUMBERS -> radio()
                FieldPanel.TRAY -> tray()
                FieldPanel.SHADOW -> bubbles()
                FieldPanel.DRILLS -> stopwatch()
                FieldPanel.LISTENING -> headphones()
                FieldPanel.LEGEND -> passport()
                FieldPanel.CIPHER -> letterCards()
            }
        }
    }
}

private fun DrawScope.radio() {
    stroke(Paper, 66f, 34f, 88f, 8f, 4f)
    disc(Red, 88f, 8f, 5f)
    box(Ink, 6f, 34f, 88f, 58f, 8f)
    box(Paper, 12f, 40f, 76f, 46f, 4f)
    disc(Ink, 34f, 63f, 18f)
    disc(Gold, 34f, 63f, 13f)
    disc(Ink, 34f, 63f, 4f)
    box(Red, 58f, 47f, 25f, 11f, 2f)
    stroke(Paper, 74f, 48f, 74f, 57f, 2f)
    for (row in 0..2) stroke(Ink, 60f, 66f + row * 7f, 81f, 66f + row * 7f, 3f)
}

private fun DrawScope.tray() {
    disc(Red, 28f, 42f, 15f)
    stroke(Ink, 28f, 28f, 33f, 20f, 3f)
    box(Ink, 48f, 20f, 18f, 38f, 3f)
    box(Paper, 48f, 32f, 18f, 13f, 0f)
    shape(Paper, 72f to 57f, 82f to 30f, 92f to 57f)
    disc(Red, 82f, 28f, 4f)
    box(Ink, 2f, 57f, 96f, 11f, 5f)
    shape(Ink, 12f to 66f, 88f to 66f, 80f to 80f, 20f to 80f)
    box(Red, 24f, 84f, 52f, 4f, 2f)
}

private fun DrawScope.bubbles() {
    box(Red, 6f, 8f, 66f, 42f, 8f)
    shape(Red, 16f to 48f, 34f to 48f, 16f to 64f)
    box(Gold, 28f, 36f, 66f, 42f, 8f)
    shape(Gold, 66f to 76f, 84f to 76f, 84f to 92f)
    val heights = listOf(10f, 20f, 28f, 16f, 24f, 12f)
    heights.forEachIndexed { index, h ->
        val x = 41f + index * 8f
        stroke(Ink, x, 57f - h / 2f, x, 57f + h / 2f, 4f)
    }
}

private fun DrawScope.stopwatch() {
    box(Ink, 48f, 2f, 20f, 10f, 3f)
    box(Ink, 54f, 10f, 8f, 10f, 0f)
    box(Ink, 84f, 16f, 12f, 9f, 3f, tilt = 45f)
    disc(Ink, 58f, 56f, 39f)
    disc(Paper, 58f, 56f, 30f)
    drawArc(
        Gold,
        startAngle = -90f,
        sweepAngle = 120f,
        useCenter = true,
        topLeft = Offset(33f, 31f),
        size = Size(50f, 50f),
    )
    for (tick in 0 until 12) {
        rotate(tick * 30f, Offset(58f, 56f)) { stroke(Ink, 58f, 29f, 58f, 33f, 2.4f) }
    }
    stroke(Red, 58f, 56f, 58f, 36f, 4f)
    stroke(Red, 58f, 56f, 74f, 65f, 4f)
    disc(Ink, 58f, 56f, 5f)
    stroke(Gold, 2f, 42f, 13f, 42f, 4f)
    stroke(Gold, 2f, 56f, 9f, 56f, 4f)
    stroke(Gold, 2f, 70f, 13f, 70f, 4f)
}

private fun DrawScope.headphones() {
    drawArc(
        Ink,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(16f, 14f),
        size = Size(68f, 76f),
        style = Stroke(width = 11f),
    )
    box(Ink, 10.5f, 50f, 11f, 16f, 0f)
    box(Ink, 78.5f, 50f, 11f, 16f, 0f)
    box(Gold, 6f, 52f, 22f, 36f, 7f)
    box(Gold, 72f, 52f, 22f, 36f, 7f)
    box(Ink, 24f, 56f, 6f, 28f, 3f)
    box(Ink, 70f, 56f, 6f, 28f, 3f)
    val heights = listOf(12f, 26f, 16f)
    heights.forEachIndexed { index, h ->
        val x = 40f + index * 10f
        stroke(Paper, x, 70f - h / 2f, x, 70f + h / 2f, 5f)
    }
}

private fun DrawScope.passport() {
    box(Gold, 26f, 6f, 62f, 82f, 5f, tilt = 9f)
    box(Red, 14f, 10f, 62f, 84f, 5f)
    stroke(Gold, 22f, 20f, 68f, 20f, 3f)
    star(Gold, 45f, 48f, 19f)
    stroke(Gold, 27f, 76f, 63f, 76f, 3.4f)
    stroke(Gold, 34f, 84f, 56f, 84f, 3.4f)
}

private fun DrawScope.letterCards() {
    box(Gold, 8f, 14f, 46f, 62f, 5f, tilt = -12f)
    rotate(-12f, Offset(31f, 45f)) {
        stroke(Ink, 21f, 62f, 31f, 28f, 6f)
        stroke(Ink, 41f, 62f, 31f, 28f, 6f)
        stroke(Ink, 25f, 52f, 37f, 52f, 5f)
    }
    box(Paper, 46f, 24f, 46f, 62f, 5f, tilt = 8f)
    rotate(8f, Offset(69f, 55f)) {
        stroke(Ink, 69f, 39f, 69f, 71f, 6f)
        stroke(Ink, 56f, 39f, 82f, 71f, 5f)
        stroke(Ink, 82f, 39f, 56f, 71f, 5f)
    }
}

private fun DrawScope.box(color: Color, x: Float, y: Float, w: Float, h: Float, corner: Float, tilt: Float = 0f) {
    rotate(tilt, Offset(x + w / 2f, y + h / 2f)) {
        drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(corner))
    }
}

private fun DrawScope.disc(color: Color, x: Float, y: Float, radius: Float) {
    drawCircle(color, radius, Offset(x, y))
}

private fun DrawScope.stroke(color: Color, x1: Float, y1: Float, x2: Float, y2: Float, width: Float) {
    drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = width, cap = StrokeCap.Round)
}

private fun DrawScope.shape(color: Color, vararg points: Pair<Float, Float>) {
    val path = Path()
    points.forEachIndexed { index, (x, y) -> if (index == 0) path.moveTo(x, y) else path.lineTo(x, y) }
    path.close()
    drawPath(path, color)
}

private fun DrawScope.star(color: Color, x: Float, y: Float, radius: Float) {
    val points = Array(STAR_POINTS * 2) { index ->
        val reach = if (index % 2 == 0) radius else radius * STAR_INNER
        val angle = Math.PI * index / STAR_POINTS - Math.PI / 2
        x + reach * kotlin.math.cos(angle).toFloat() to y + reach * kotlin.math.sin(angle).toFloat()
    }
    shape(color, *points)
}

private const val GRID = 100f
private const val STAR_POINTS = 5
private const val STAR_INNER = 0.4f
private val Paper = Color(0xFFF7F7F5)
private val Ink = Color(0xFF17171A)
private val Gold = Color(0xFFF2B61F)
private val Red = Color(0xFFD63A20)
