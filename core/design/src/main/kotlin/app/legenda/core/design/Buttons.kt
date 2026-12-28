package app.legenda.core.design

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

enum class Tone {
    PRIMARY,
    RED,
    MUSTARD,
    PLAIN,
    ;

    companion object {
        val TEAL = PRIMARY
    }
}

private val ButtonDepth = 4.dp
private val ButtonFaceHeight = 52.dp

@Composable
fun PressButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    tone: Tone = Tone.PRIMARY,
    enabled: Boolean = true,
    icon: LgIcon? = null,
) {
    val colors = Lg.colors
    val source = remember { MutableInteractionSource() }
    val (face, edge, content) = when {
        !enabled -> Triple(colors.surface, colors.surface, colors.inkMuted)
        else -> when (tone) {
            Tone.PRIMARY -> Triple(colors.primary, colors.primaryEdge, colors.onPrimary)
            Tone.RED -> Triple(colors.red, colors.redEdge, colors.onRed)
            Tone.MUSTARD -> Triple(colors.mustard, colors.mustardEdge, colors.onMustard)
            Tone.PLAIN -> Triple(colors.raised, colors.line, colors.ink)
        }
    }
    PrintedFace(
        modifier = modifier,
        faceModifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = ButtonFaceHeight),
        interactionSource = source,
        enabled = enabled,
        onClick = onClick,
        shape = Lg.shape.medium,
        depth = ButtonDepth,
        faceColor = face,
        edgeColor = edge,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Lg.space.lg, vertical = Lg.space.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                LgIconView(icon = icon, contentDescription = null, tint = content)
                Spacer(Modifier.width(Lg.space.sm))
            }
            Text(text, style = Lg.type.bodyStrong, color = content)
        }
    }
}

@Composable
fun QuietButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: LgIcon? = null,
) {
    TextButton(onClick = onClick, modifier = modifier.defaultMinSize(minHeight = 48.dp)) {
        if (icon != null) {
            LgIconView(icon = icon, contentDescription = null, tint = Lg.colors.primary)
            Spacer(Modifier.width(Lg.space.sm))
        }
        Text(text, style = Lg.type.bodyStrong, color = Lg.colors.primary)
    }
}

@Composable
fun SpeakerButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    playing: Boolean = false,
    large: Boolean = false,
    contentDescription: String = "Play",
) {
    val colors = Lg.colors
    val source = remember { MutableInteractionSource() }
    val side = if (large) 72.dp else 48.dp
    val face = if (playing) colors.mustard else colors.primary
    val edge = if (playing) colors.mustardEdge else colors.primaryEdge
    val glyph = if (playing) colors.onMustard else colors.onPrimary
    val glyphSize = if (large) 36.dp else 24.dp
    PrintedFace(
        modifier = modifier
            .size(side)
            .semantics { this.contentDescription = contentDescription },
        faceModifier = Modifier.fillMaxSize(),
        interactionSource = source,
        enabled = true,
        onClick = onClick,
        shape = Lg.shape.medium,
        depth = ButtonDepth,
        faceColor = face,
        edgeColor = edge,
    ) {
        if (playing) {
            WaveGlyph(tint = glyph, glyph = glyphSize)
        } else {
            LgIconView(
                icon = LgIcon.SPEAKER,
                contentDescription = null,
                tint = glyph,
                modifier = Modifier.size(glyphSize),
            )
        }
    }
}

@Composable
private fun WaveGlyph(tint: Color, glyph: Dp) {
    val reduceMotion = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "speaker wave")
    val cycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "speaker wave cycle",
    )
    val phase = if (reduceMotion) 0f else cycle
    Canvas(Modifier.size(glyph)) {
        val barWidth = 3.dp.toPx()
        val gap = (size.width - BarCount * barWidth) / (BarCount - 1)
        for (index in 0 until BarCount) {
            val swing = 0.5f + 0.5f * sin(TwoPi * (phase + index * 0.33f))
            val height = size.height * (0.35f + 0.65f * swing)
            drawRoundRect(
                color = tint,
                topLeft = Offset(index * (barWidth + gap), (size.height - height) / 2f),
                size = Size(barWidth, height),
                cornerRadius = CornerRadius(barWidth / 2f),
            )
        }
    }
}

private const val BarCount = 3
private val TwoPi = 2f * PI.toFloat()
