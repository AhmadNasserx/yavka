package app.legenda.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun MatchboxLabel(unitId: String, modifier: Modifier = Modifier, locked: Boolean = false) {
    val colors = Lg.colors
    val shape = RoundedCornerShape(4.dp)
    val state = if (locked) "Locked" else "Unlocked"
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
            .clip(shape)
            .background(if (locked) colors.surface else colors.mustardSoft, shape)
            .border(1.dp, colors.mustardEdge, shape)
            .semantics { contentDescription = "Matchbox label, unit $unitId, $state" }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (locked) "-" else unitId.uppercase(),
            style = Lg.type.label,
            color = if (locked) colors.inkMuted else colors.ink,
        )
    }
}
