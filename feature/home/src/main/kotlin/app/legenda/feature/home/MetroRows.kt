package app.legenda.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.legenda.core.design.LgColors
import app.legenda.core.design.Lg

private val RAIL_WIDTH = 44.dp
private val LINE_WIDTH = 6.dp
private val DOT_CENTRE_Y = 24.dp
val RAIL_GUTTER = 20.dp

/** The shape of a station on the line. Each state has its own shape, so colour is never the only signal. */
enum class Dot { FINISHED, CURRENT, OPEN, LOCKED, STAGE, EXAM }

/**
 * A row of the metro line. The rail on the left is drawn over the full height of the row, so rows
 * placed one after another make one continuous line in the stage colour.
 */
@Composable
fun RailRow(
    color: Color,
    dot: Dot,
    topSpace: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Lg.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = RAIL_GUTTER)
            .height(IntrinsicSize.Min),
    ) {
        Box(
            modifier = Modifier
                .width(RAIL_WIDTH)
                .fillMaxHeight()
                .drawBehind { drawRail(color, dot, colors) },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = topSpace + 12.dp, bottom = 12.dp),
            content = content,
        )
    }
}

private fun DrawScope.drawRail(color: Color, dot: Dot, colors: LgColors) {
    val centreX = size.width / 2f
    val lineWidth = LINE_WIDTH.toPx()
    drawRect(
        color = color,
        topLeft = Offset(centreX - lineWidth / 2f, 0f),
        size = Size(lineWidth, size.height),
    )
    drawDot(dot, Offset(centreX, DOT_CENTRE_Y.toPx()), color, colors)
}

private fun DrawScope.drawDot(dot: Dot, centre: Offset, color: Color, colors: LgColors) {
    val unit = 1.dp.toPx()
    val wall = colors.wall
    when (dot) {
        Dot.FINISHED -> {
            drawCircle(color = wall, radius = 10 * unit, center = centre)
            drawCircle(color = color, radius = 8 * unit, center = centre)
        }
        Dot.CURRENT -> {
            drawCircle(color = wall, radius = 14 * unit, center = centre)
            drawCircle(color = color, radius = 11 * unit, center = centre, style = Stroke(width = 4 * unit))
            drawCircle(color = color, radius = 4 * unit, center = centre)
        }
        Dot.OPEN -> {
            drawCircle(color = wall, radius = 10 * unit, center = centre)
            drawCircle(color = color, radius = 8 * unit, center = centre, style = Stroke(width = 3 * unit))
        }
        Dot.LOCKED -> {
            drawCircle(color = wall, radius = 10 * unit, center = centre)
            drawCircle(color = colors.inkMuted, radius = 8 * unit, center = centre, style = Stroke(width = 2 * unit))
        }
        Dot.STAGE -> {
            drawCircle(color = wall, radius = 15 * unit, center = centre)
            drawCircle(color = color, radius = 12 * unit, center = centre)
        }
        Dot.EXAM -> {
            drawRect(
                color = wall,
                topLeft = Offset(centre.x - 11 * unit, centre.y - 11 * unit),
                size = Size(22 * unit, 22 * unit),
            )
            drawRect(
                color = color,
                topLeft = Offset(centre.x - 8 * unit, centre.y - 8 * unit),
                size = Size(16 * unit, 16 * unit),
            )
        }
    }
}
