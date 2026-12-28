package app.legenda.core.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * The streak as a lit match, always next to its [count]. A lit match has a flickering two-tone
 * flame; an unlit one has a grey head, or is burnt out when [count] is zero.
 */
@Composable
fun StreakMatch(count: Int, lit: Boolean, modifier: Modifier = Modifier) {
    val colors = Lg.colors
    val reduceMotion = LocalReduceMotion.current
    val clock = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(lit, reduceMotion) {
        if (lit && !reduceMotion) {
            while (true) {
                withFrameNanos { clock.floatValue = it / NANOS_PER_SECOND }
            }
        }
    }
    val days = if (count == 1) "day" else "days"
    val state = if (lit) "lit today" else "not lit today"
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "Streak: $count $days, $state"
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Canvas(modifier = Modifier.size(width = MATCH_WIDTH, height = MATCH_HEIGHT)) {
            val burnt = !lit && count == 0
            val flicker = if (lit && !reduceMotion) clock.floatValue else 0f
            drawMatch(lit = lit, burnt = burnt, flicker = flicker, colors = colors)
        }
        Text(text = "$count", style = Lg.type.bodyStrong, color = colors.ink)
    }
}

private val MATCH_WIDTH = 14.dp
private val MATCH_HEIGHT = 38.dp
private const val NANOS_PER_SECOND = 1_000_000_000f
private const val DESIGN_WIDTH = 14f
private const val DESIGN_HEIGHT = 38f
private const val HEAD_TOP = 15f
private const val HEAD_BOTTOM = 21.5f
private const val BURNT_TOP = 20f
private const val STICK_BOTTOM = 37f
private const val FLAME_BASE = 16f
private const val FLAME_TIP = 1.5f
private const val FLICKER_SWING = 0.05f
private const val FLICKER_PERIOD = 1.3f
private const val TIP_SWAY = 0.45f
private const val SWAY_PERIOD = 2.1f

private fun DrawScope.drawMatch(lit: Boolean, burnt: Boolean, flicker: Float, colors: LgColors) {
    val fit = min(size.width / DESIGN_WIDTH, size.height / DESIGN_HEIGHT)
    val originX = (size.width - DESIGN_WIDTH * fit) / 2f
    val originY = (size.height - DESIGN_HEIGHT * fit) / 2f
    withTransform({
        translate(originX, originY)
        scale(fit, fit, Offset.Zero)
    }) {
        drawRoundRect(
            color = colors.mustardEdge,
            topLeft = Offset(5.5f, BURNT_TOP),
            size = Size(3f, STICK_BOTTOM - BURNT_TOP),
            cornerRadius = CornerRadius(1.2f),
        )
        if (burnt) {
            drawRoundRect(
                color = colors.inkMuted,
                topLeft = Offset(5.5f, BURNT_TOP),
                size = Size(3f, 8f),
                cornerRadius = CornerRadius(1.2f),
            )
            return@withTransform
        }
        drawRoundRect(
            color = if (lit) colors.mustardEdge else colors.line,
            topLeft = Offset(4.5f, HEAD_TOP),
            size = Size(5f, HEAD_BOTTOM - HEAD_TOP),
            cornerRadius = CornerRadius(2.4f),
        )
        if (lit) {
            val scaleY = 1f + FLICKER_SWING * sin(TAU * flicker / FLICKER_PERIOD)
            val tipY = FLAME_BASE - (FLAME_BASE - FLAME_TIP) * scaleY
            val tipX = 7f + TIP_SWAY * sin(TAU * flicker / SWAY_PERIOD)
            drawPath(flamePath(tipX, tipY, outer = true), colors.mustard)
            drawPath(flamePath(tipX, tipY + INNER_TIP_OFFSET, outer = false), colors.mustardSoft)
        }
    }
}

private const val INNER_TIP_OFFSET = 5.5f

private fun flamePath(tipX: Float, tipY: Float, outer: Boolean): Path {
    val baseY = if (outer) FLAME_BASE else FLAME_BASE - 0.5f
    val spread = if (outer) 3.4f else 1.9f
    val path = Path()
    path.moveTo(7f, baseY)
    path.cubicTo(7f - spread, baseY - 2.8f, 7f - spread * 0.8f, (baseY + tipY) / 2f, tipX, tipY)
    path.cubicTo(7f + spread * 0.8f, (baseY + tipY) / 2f, 7f + spread, baseY - 2.8f, 7f, baseY)
    path.close()
    return path
}

private val TAU = 2f * PI.toFloat()
