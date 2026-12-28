package app.legenda.feature.session

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.legenda.core.design.ChoiceState
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LgIconView
import app.legenda.core.design.RussianText
import app.legenda.core.engine.session.Exercise

/**
 * Two columns of tiles, tapped in pairs. Each column has its own shuffle, shown once per item so the
 * pairs do not line up by position. Tile indices are pair indices, as the engine expects.
 */
@Composable
internal fun MatchItem(
    item: Exercise.Match,
    ui: SessionUi,
    onLeft: (Int) -> Unit,
    onRight: (Int) -> Unit,
) {
    val leftOrder = remember(ui.presentation) { item.pairs.indices.shuffled() }
    val rightOrder = remember(ui.presentation) { item.pairs.indices.shuffled() }
    ItemFrame(
        instruction = "Tap a word, then its meaning.",
        prompt = {},
        answer = {
            Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.sm), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
                    leftOrder.forEach { index ->
                        MatchTile(
                            text = showRu(item.pairs[index].ru),
                            state = tileState(index, ui, left = true),
                            russian = true,
                            onClick = { onLeft(index) },
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
                    rightOrder.forEach { index ->
                        MatchTile(
                            text = item.pairs[index].en,
                            state = tileState(index, ui, left = false),
                            russian = false,
                            onClick = { onRight(index) },
                        )
                    }
                }
            }
        },
    )
}

private fun tileState(index: Int, ui: SessionUi, left: Boolean): ChoiceState {
    val flash = ui.matchFlash
    val flashed = flash != null && (if (left) flash.first else flash.second) == index
    val selected = if (left) ui.matchLeft == index else ui.matchRight == index
    return when {
        index in ui.matched -> ChoiceState.CORRECT
        flashed -> ChoiceState.WRONG
        selected -> ChoiceState.SELECTED
        else -> ChoiceState.IDLE
    }
}

/** A match tile. Matched and wrong are shown by an icon and a spoken state as well as by colour. */
@Composable
private fun MatchTile(text: String, state: ChoiceState, russian: Boolean, onClick: () -> Unit) {
    val colors = Lg.colors
    val (fill, edge, mark) = when (state) {
        ChoiceState.CORRECT -> Triple(colors.goodSoft, colors.goodEdge, LgIcon.CHECK)
        ChoiceState.WRONG -> Triple(colors.redSoft, colors.redEdge, LgIcon.CLOSE)
        ChoiceState.SELECTED -> Triple(colors.raised, colors.primary, null)
        else -> Triple(colors.raised, colors.line, null)
    }
    val description = when (state) {
        ChoiceState.CORRECT -> "Matched"
        ChoiceState.WRONG -> "Not a pair"
        ChoiceState.SELECTED -> "Selected"
        else -> null
    }
    val shape = RoundedCornerShape(6.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .background(fill, shape)
            .border(1.5.dp, edge, shape)
            .clickable(role = Role.Button, enabled = state != ChoiceState.CORRECT, onClick = onClick)
            .padding(horizontal = Lg.space.md, vertical = Lg.space.sm)
            .semantics { description?.let { stateDescription = it } },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Lg.space.xs),
    ) {
        if (russian) {
            RussianText(text, style = Lg.type.bodyStrong, color = colors.ink, modifier = Modifier.weight(1f))
        } else {
            Text(text, style = Lg.type.bodyStrong, color = colors.ink, modifier = Modifier.weight(1f))
        }
        mark?.let {
            LgIconView(
                icon = it,
                contentDescription = null,
                tint = if (state == ChoiceState.WRONG) colors.redEdge else colors.goodEdge,
            )
        }
    }
}
