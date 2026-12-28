package app.legenda.core.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

private val FocusStroke = 3.dp
private val CardBorder = 1.5.dp
private val JoltSteps = floatArrayOf(-6f, 6f, -6f)
private const val JoltStepMillis = 45

internal fun Modifier.focusRing(visible: Boolean, shape: Shape, color: Color): Modifier =
    if (!visible) {
        this
    } else {
        drawWithContent {
            drawContent()
            drawOutline(
                outline = shape.createOutline(size, layoutDirection, this),
                color = color,
                style = Stroke(width = FocusStroke.toPx()),
            )
        }
    }

/**
 * A face with a printed offset edge underneath. The face rests [depth] above the edge and
 * travels down onto it while pressed, or while [pressedIn] is set. [modifier] sizes the whole
 * piece, [faceModifier] sizes the face inside the edge.
 */
@Composable
internal fun PrintedFace(
    modifier: Modifier,
    faceModifier: Modifier,
    interactionSource: MutableInteractionSource,
    enabled: Boolean,
    onClick: () -> Unit,
    shape: Shape,
    depth: Dp,
    faceColor: Color,
    edgeColor: Color,
    borderColor: Color? = null,
    pressedIn: Boolean = false,
    jolt: Boolean = false,
    alignment: Alignment = Alignment.Center,
    content: @Composable () -> Unit,
) {
    val colors = Lg.colors
    val reduceMotion = LocalReduceMotion.current
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val sinking = (pressed && enabled) || pressedIn
    val travel by animateDpAsState(
        targetValue = if (sinking) depth else 0.dp,
        animationSpec = when {
            reduceMotion -> snap()
            sinking -> tween(durationMillis = 60)
            else -> spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        },
        label = "printed travel",
    )
    val face by animateColorAsState(faceColor, tween(durationMillis = 180), label = "printed face")
    val edge by animateColorAsState(edgeColor, tween(durationMillis = 180), label = "printed edge")
    val border by animateColorAsState(
        borderColor ?: Color.Transparent,
        tween(durationMillis = 180),
        label = "printed border",
    )
    val sideways = remember { Animatable(0f) }
    LaunchedEffect(jolt) {
        if (jolt && !reduceMotion) {
            for (x in JoltSteps) {
                sideways.animateTo(x, tween(durationMillis = JoltStepMillis))
            }
            sideways.animateTo(0f, tween(durationMillis = JoltStepMillis))
        }
    }
    Box(
        modifier = modifier
            .focusRing(focused, shape, colors.ink)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        propagateMinConstraints = true,
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = depth)
                .clip(shape)
                .background(edge),
        )
        Box(modifier = Modifier.padding(bottom = depth), propagateMinConstraints = true) {
            Box(
                modifier = faceModifier
                    .offset { IntOffset(sideways.value.dp.roundToPx(), travel.roundToPx()) }
                    .clip(shape)
                    .background(face)
                    .border(width = CardBorder, color = border, shape = shape),
                contentAlignment = alignment,
            ) {
                content()
            }
        }
    }
}
