package app.legenda.feature.games

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.legenda.core.design.Lg

/** The digit keypad. Keys are at least 64dp; Send and Delete sit in the bottom row. */
@Composable
fun StationKeypad(
    enabled: Boolean,
    sendEnabled: Boolean,
    onDigit: (Char) -> Unit,
    onDelete: () -> Unit,
    onSend: () -> Unit,
) {
    val colors = Lg.colors
    Column(verticalArrangement = Arrangement.spacedBy(KEY_GAP)) {
        listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9')).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(KEY_GAP)) {
                row.forEach { digit ->
                    Key(
                        label = digit.toString(),
                        description = "Digit $digit",
                        enabled = enabled,
                        face = colors.raised,
                        edge = colors.line,
                        ink = colors.ink,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigit(digit) },
                        poster = true,
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(KEY_GAP)) {
            Key(
                label = "Delete",
                description = "Delete the last digit",
                enabled = enabled,
                face = colors.surface,
                edge = colors.line,
                ink = colors.ink,
                modifier = Modifier.weight(1f),
                onClick = onDelete,
                poster = false,
            )
            Key(
                label = "0",
                description = "Digit 0",
                enabled = enabled,
                face = colors.raised,
                edge = colors.line,
                ink = colors.ink,
                modifier = Modifier.weight(1f),
                onClick = { onDigit('0') },
                poster = true,
            )
            Key(
                label = "Send",
                description = "Send the number",
                enabled = enabled && sendEnabled,
                face = colors.primary,
                edge = colors.primaryEdge,
                ink = colors.onPrimary,
                modifier = Modifier.weight(1f),
                onClick = onSend,
                poster = false,
            )
        }
    }
}

/** A printed key: the face sits on a darker edge drawn behind it, and presses down onto the edge. */
@Composable
private fun Key(
    label: String,
    description: String,
    enabled: Boolean,
    face: Color,
    edge: Color,
    ink: Color,
    modifier: Modifier,
    onClick: () -> Unit,
    poster: Boolean,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shape = Lg.shape.medium
    val colors = Lg.colors
    val edgeColor = if (enabled) edge else colors.line
    Box(
        modifier = modifier
            .drawBehind { drawRoundRect(color = edgeColor, cornerRadius = CornerRadius(CORNER.toPx())) }
            .padding(bottom = EDGE)
            .semantics {
                contentDescription = description
                role = Role.Button
            }
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = KEY_HEIGHT - EDGE)
                .offset(y = if (pressed) EDGE else 0.dp)
                .background(if (enabled) face else colors.surface, shape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = if (poster) Lg.type.poster else Lg.type.bodyStrong,
                color = if (enabled) ink else colors.inkMuted,
                modifier = Modifier.padding(vertical = Lg.space.xs),
            )
        }
    }
}

private val KEY_HEIGHT = 68.dp
private val KEY_GAP = 8.dp
private val EDGE = 4.dp
private val CORNER = 6.dp
