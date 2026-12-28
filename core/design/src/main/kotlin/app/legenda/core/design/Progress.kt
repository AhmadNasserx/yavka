package app.legenda.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun ProgressStrip(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = Lg.colors.teal,
) {
    LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = modifier.fillMaxWidth().height(8.dp),
        color = color,
        trackColor = Lg.colors.line,
    )
}

@Composable
fun WeekBars(values: List<Int>, goal: Int, modifier: Modifier = Modifier) {
    val colors = Lg.colors
    val safeGoal = goal.coerceAtLeast(1)
    Row(
        modifier = modifier.fillMaxWidth().height(88.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        values.forEach { xp ->
            val fraction = (xp.toFloat() / safeGoal).coerceIn(0f, 1f).coerceAtLeast(0.04f)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(fraction)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (xp >= goal) colors.teal else colors.tealSoft),
            )
        }
    }
}

@Composable
fun Waveform(level: Float, modifier: Modifier = Modifier, active: Boolean = true) {
    val colors = Lg.colors
    val amplitude = level.coerceIn(0f, 1f)
    Row(
        modifier = modifier.fillMaxWidth().height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        repeat(24) { index ->
            val scale = if (index % 2 == 0) 1f else 0.6f
            val barHeight = if (active) (12f + 36f * amplitude * scale).dp else 4.dp
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.teal),
            )
        }
    }
}
