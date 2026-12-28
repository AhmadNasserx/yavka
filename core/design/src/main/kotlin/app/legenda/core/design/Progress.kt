package app.legenda.core.design

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.TextStyle as DayNameStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val StripHeight = 10.dp
private val BarCorner = 4.dp
private val WeekHeight = 88.dp
private val WeekGap = 8.dp
private val MinWeekBar = 2.dp
private const val WeekHeadroom = 1.15f
private const val WaveBars = 24
private const val WaveCycleMillis = 1400

@Composable
fun ProgressStrip(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = Lg.colors.primary,
) {
    val track = Lg.colors.line
    val target = progress.coerceIn(0f, 1f)
    val shown by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 260),
        label = "progress strip",
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(StripHeight)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(target, 0f..1f) },
    ) {
        val corner = CornerRadius(BarCorner.toPx())
        drawRoundRect(color = track, size = size, cornerRadius = corner)
        drawRoundRect(color = color, size = Size(size.width * shown, size.height), cornerRadius = corner)
    }
}

/**
 * One bar per day, oldest first, scaled so that the goal line and the tallest day both fit with
 * headroom. [labels] are the one-letter day names under each bar; when empty they are derived
 * from today's weekday, counting back over the values.
 */
@Composable
fun WeekBars(
    values: List<Int>,
    goal: Int,
    modifier: Modifier = Modifier,
    labels: List<String> = emptyList(),
) {
    val colors = Lg.colors
    val safeGoal = goal.coerceAtLeast(1)
    val highest = values.maxOrNull() ?: 0
    val scale = maxOf(safeGoal, highest) * WeekHeadroom
    val goalFraction = safeGoal / scale
    val dayLetters = labels.ifEmpty { weekdayLetters(values.size) }
    val today = LocalDate.now()
    val locale = Locale.getDefault()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(WeekHeight)) {
            Row(
                modifier = Modifier.matchParentSize(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(WeekGap),
            ) {
                values.forEachIndexed { index, xp ->
                    val day = today.minusDays((values.size - 1 - index).toLong())
                    val dayName = day.dayOfWeek.getDisplayName(DayNameStyle.FULL, locale)
                    val reached = xp >= safeGoal
                    val status = if (reached) "goal reached" else "below goal"
                    val bar = maxOf(MinWeekBar, WeekHeight * (xp / scale).coerceIn(0f, 1f))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics { contentDescription = "$dayName, $xp XP of $safeGoal, $status" },
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(bar)
                                .clip(RoundedCornerShape(BarCorner))
                                .background(if (reached) colors.mustard else colors.line),
                        )
                    }
                }
            }
            Canvas(modifier = Modifier.matchParentSize().clearAndSetSemantics {}) {
                val y = size.height * (1f - goalFraction)
                drawLine(
                    color = colors.ink,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 2.dp.toPx(),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(WeekGap),
        ) {
            dayLetters.forEach { letter ->
                Text(
                    text = letter,
                    style = Lg.type.small,
                    color = colors.inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun weekdayLetters(count: Int): List<String> {
    val today = LocalDate.now()
    val locale = Locale.getDefault()
    return (0 until count).map { index ->
        today.minusDays((count - 1 - index).toLong())
            .dayOfWeek
            .getDisplayName(DayNameStyle.SHORT, locale)
            .take(1)
            .uppercase(locale)
    }
}

@Composable
fun Waveform(level: Float, modifier: Modifier = Modifier, active: Boolean = true) {
    val colors = Lg.colors
    val reduceMotion = LocalReduceMotion.current
    val amplitude by animateFloatAsState(
        targetValue = if (active) level.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "waveform level",
    )
    val transition = rememberInfiniteTransition(label = "waveform")
    val cycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = WaveCycleMillis, easing = LinearEasing)),
        label = "waveform cycle",
    )
    val moving = active && !reduceMotion
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clearAndSetSemantics {},
    ) {
        val minHeight = 4.dp.toPx()
        val barWidth = 4.dp.toPx()
        val gap = (size.width - WaveBars * barWidth) / (WaveBars - 1)
        val tint = if (active) colors.primary else colors.line
        for (index in 0 until WaveBars) {
            val swing = if (moving) 0.55f + 0.45f * abs(sin(cycle + index * 0.7f)) else 1f
            val height = minHeight + (size.height - minHeight) * amplitude * swing
            drawRoundRect(
                color = tint,
                topLeft = Offset(index * (barWidth + gap), (size.height - height) / 2f),
                size = Size(barWidth, height),
                cornerRadius = CornerRadius(barWidth / 2f),
            )
        }
    }
}
