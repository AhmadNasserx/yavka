package app.legenda.core.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp

enum class ChoiceState { IDLE, SELECTED, CORRECT, WRONG, DIMMED }

private val CardDepth = 3.dp

@Composable
fun ChoiceCard(
    text: String,
    state: ChoiceState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    russian: Boolean = false,
) {
    val colors = Lg.colors
    val source = remember { MutableInteractionSource() }
    val look = cardLook(state)
    PrintedFace(
        modifier = modifier.fillMaxWidth().stateDescribed(state),
        faceModifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        interactionSource = source,
        enabled = state == ChoiceState.IDLE || state == ChoiceState.SELECTED,
        onClick = onClick,
        shape = Lg.shape.medium,
        depth = CardDepth,
        faceColor = look.face,
        edgeColor = look.edge,
        borderColor = look.border,
        pressedIn = state == ChoiceState.CORRECT,
        jolt = state == ChoiceState.WRONG,
        alignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = text,
                    style = if (russian) Lg.type.russian else Lg.type.bodyStrong,
                    color = if (state == ChoiceState.DIMMED) colors.inkMuted else colors.ink,
                )
                if (supporting != null) {
                    Text(supporting, style = Lg.type.small, color = colors.inkMuted)
                }
            }
            VerdictMark(state)
        }
    }
}

@Composable
fun Tile(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: ChoiceState = ChoiceState.IDLE,
) {
    val source = remember { MutableInteractionSource() }
    val look = cardLook(state)
    PrintedFace(
        modifier = modifier.stateDescribed(state),
        faceModifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
        interactionSource = source,
        enabled = state == ChoiceState.IDLE,
        onClick = onClick,
        shape = Lg.shape.small,
        depth = CardDepth,
        faceColor = look.face,
        edgeColor = look.edge,
        borderColor = look.border,
        pressedIn = state == ChoiceState.CORRECT,
        jolt = state == ChoiceState.WRONG,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(text, style = Lg.type.russian, color = Lg.colors.ink)
            VerdictMark(state)
        }
    }
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Lg.colors
    val shape = Lg.shape.medium
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val interaction = if (onClick != null) {
        Modifier
            .focusRing(focused, shape, colors.ink)
            .clickable(
                interactionSource = source,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
    } else {
        Modifier
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface, shape)
            .then(interaction)
            .padding(padding),
        content = content,
    )
}

private class CardLook(val face: Color, val edge: Color, val border: Color?)

@Composable
private fun cardLook(state: ChoiceState): CardLook {
    val colors = Lg.colors
    return when (state) {
        ChoiceState.IDLE -> CardLook(colors.raised, colors.line, colors.line)
        ChoiceState.SELECTED -> CardLook(colors.raised, colors.primary, colors.primary)
        ChoiceState.CORRECT -> CardLook(colors.goodSoft, colors.goodEdge, null)
        ChoiceState.WRONG -> CardLook(colors.redSoft, colors.redEdge, null)
        ChoiceState.DIMMED -> CardLook(colors.surface, colors.surface, null)
    }
}

private fun Modifier.stateDescribed(state: ChoiceState): Modifier {
    val description = when (state) {
        ChoiceState.SELECTED -> "Selected"
        ChoiceState.CORRECT -> "Correct"
        ChoiceState.WRONG -> "Wrong"
        ChoiceState.IDLE, ChoiceState.DIMMED -> return this
    }
    return semantics { stateDescription = description }
}

/** Ink for verdict words and icons; the dark theme uses the brighter tone to keep contrast on soft fills. */
internal fun verdictInk(correct: Boolean, colors: LgColors): Color = when {
    correct && colors.isDark -> colors.good
    correct -> colors.goodEdge
    colors.isDark -> colors.red
    else -> colors.redEdge
}

@Composable
private fun VerdictMark(state: ChoiceState) {
    val correct = state == ChoiceState.CORRECT
    if (!correct && state != ChoiceState.WRONG) return
    val colors = Lg.colors
    val reduceMotion = LocalReduceMotion.current
    val stamp = remember { Animatable(1f) }
    LaunchedEffect(state) {
        if (correct && !reduceMotion) {
            stamp.snapTo(1.25f)
            stamp.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }
    val tint = verdictInk(correct, colors)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        LgIconView(
            icon = if (correct) LgIcon.CHECK else LgIcon.CLOSE,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.graphicsLayer {
                scaleX = stamp.value
                scaleY = stamp.value
            },
        )
        Text(if (correct) "Correct" else "Wrong", style = Lg.type.label, color = tint)
    }
}
