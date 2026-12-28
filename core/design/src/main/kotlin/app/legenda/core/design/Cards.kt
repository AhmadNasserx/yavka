package app.legenda.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ChoiceState { IDLE, SELECTED, CORRECT, WRONG, DIMMED }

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
    val (container, edge) = stateColors(state)
    val shape = Lg.shape.medium
    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(container, shape)
            .border(2.dp, edge, shape)
            .clickable(enabled = state == ChoiceState.IDLE || state == ChoiceState.SELECTED, onClick = onClick)
            .padding(16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = text,
                style = if (russian) Lg.type.russian else Lg.type.bodyStrong,
                color = if (state == ChoiceState.DIMMED) colors.inkMuted else colors.ink,
            )
            if (supporting != null) {
                Text(supporting, style = Lg.type.small, color = colors.inkMuted)
            }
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
    val (container, edge) = stateColors(state)
    val shape = Lg.shape.small
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(shape)
            .background(container, shape)
            .border(2.dp, edge, shape)
            .clickable(enabled = state == ChoiceState.IDLE, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = Lg.type.russian, color = Lg.colors.ink)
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
    val clickableModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface, shape)
            .border(1.dp, colors.line, shape)
            .then(clickableModifier)
            .padding(padding),
        content = content,
    )
}


@Composable
private fun stateColors(state: ChoiceState): Pair<Color, Color> {
    val colors = Lg.colors
    return when (state) {
        ChoiceState.IDLE -> colors.raised to colors.line
        ChoiceState.SELECTED -> colors.tealSoft to colors.teal
        ChoiceState.CORRECT -> colors.tealSoft to colors.tealEdge
        ChoiceState.WRONG -> colors.redSoft to colors.redEdge
        ChoiceState.DIMMED -> colors.surface to colors.line
    }
}
