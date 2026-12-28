package app.legenda.core.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import app.legenda.core.engine.progress.SessionResult

internal const val GoodAccuracy = 70
private const val FullMarks = 100
private const val NumeralSp = 120f
private const val XpSp = 48f
private const val FitMargin = 0.98f
private const val RayFallback = 0.3f
private const val MedallionDivisor = 2
private const val KindLine = "The words you missed come back in later sessions. That is how they stick."
private val MedallionSize = 96.dp
private val PosterTop = 16.dp
private val PosterBottom = 36.dp
private val SheetOverlap = 20.dp
private val XpBarWidth = 40.dp
private val XpBarHeight = 6.dp

/** Ground of the debrief poster: mustard for a clean round, primary from 70 percent, stage 4 blue below. */
internal fun debriefGround(accuracy: Int, colors: LgColors): Color = when {
    accuracy == FullMarks -> colors.mustard
    accuracy >= GoodAccuracy -> colors.primary
    else -> stageColor(4, colors.isDark)
}

/**
 * The top of the debrief: one poster under the status bar with Voron at its centre and the rays
 * behind him, the accuracy in poster type, and a paper sheet that overlaps the poster's lower edge
 * with the XP count and the facts. Emits two siblings, so the caller's column lays them out in order.
 */
@Composable
internal fun DebriefTop(
    result: SessionResult,
    accuracy: Int,
    title: String,
    mood: VoronMood,
    xp: Int,
    facts: List<Pair<Int, String>>,
) {
    val colors = Lg.colors
    val type = Lg.type
    val density = LocalDensity.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var posterHeight by remember { mutableIntStateOf(0) }
    val medallionCentre = statusTop + PosterTop + MedallionSize / MedallionDivisor
    val rayCentre = Offset(
        x = 0.5f,
        y = if (posterHeight > 0) with(density) { medallionCentre.toPx() } / posterHeight else RayFallback,
    )
    Poster(
        ink = debriefGround(accuracy, colors),
        modifier = Modifier.fillMaxWidth().onSizeChanged { posterHeight = it.height },
        rayCentre = rayCentre,
    ) {
        val on = LocalContentColor.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = Lg.space.gutter,
                    top = statusTop + PosterTop,
                    end = Lg.space.gutter,
                    bottom = PosterBottom,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Lg.space.md),
        ) {
            VoronMedallion(
                mood = mood,
                size = MedallionSize,
                rim = if (accuracy == FullMarks) colors.ink else colors.mustard,
                interactive = false,
            )
            Text(
                text = title,
                style = type.title,
                color = on,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            if (result.correct == 0) {
                Text(text = KindLine, style = type.body, color = on, textAlign = TextAlign.Center)
            } else {
                FittedText(
                    text = "$accuracy%",
                    style = type.poster.copy(fontSize = NumeralSp.sp, lineHeight = NumeralSp.sp),
                    color = on,
                )
                Text(
                    text = "${result.correct} of ${result.total} right",
                    style = type.bodyStrong,
                    color = on,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
    PosterSheet(
        overlap = SheetOverlap,
        padding = PaddingValues(horizontal = Lg.space.gutter, vertical = Lg.space.lg),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .size(XpBarWidth, XpBarHeight)
                .background(colors.mustard),
        )
        FittedText(
            text = "+$xp XP",
            style = type.poster.copy(fontSize = XpSp.sp, lineHeight = XpSp.sp),
            color = colors.ink,
        )
        if (facts.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = Lg.space.sm),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                facts.forEach { (value, label) ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(text = "$value", style = type.heading, color = colors.ink)
                        Text(
                            text = label,
                            style = type.small,
                            color = colors.inkMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Text on one line, shrunk when it would be wider than the space it is given. Keeps a poster
 * numeral inside the screen at any font scale.
 */
@Composable
internal fun FittedText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val limit = constraints.maxWidth.toFloat()
        val natural = measurer.measure(text = text, style = style, maxLines = 1, softWrap = false).size.width.toFloat()
        val fitted = if (natural > limit && natural > 0f) style.scaled(limit / natural) else style
        Text(
            text = text,
            style = fitted,
            color = color,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
        )
    }
}

private fun TextStyle.scaled(ratio: Float): TextStyle {
    val factor = ratio * FitMargin
    return copy(
        fontSize = fontSize * factor,
        lineHeight = if (lineHeight.isSpecified) lineHeight * factor else lineHeight,
    )
}
