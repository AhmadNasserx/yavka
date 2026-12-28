package app.legenda.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

enum class VoronMood { IDLE, GLAD, ALERT, ASLEEP }

/** The raven, your handler. */
@Composable
fun Voron(mood: VoronMood, modifier: Modifier = Modifier) {
    val colors = Lg.colors
    val accent = when (mood) {
        VoronMood.IDLE -> colors.inkMuted
        VoronMood.GLAD -> colors.teal
        VoronMood.ALERT -> colors.red
        VoronMood.ASLEEP -> colors.line
    }
    Box(
        modifier = modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(accent)
            .semantics { contentDescription = "Voron, your handler" },
        contentAlignment = Alignment.Center,
    ) {
        Text("V", style = Lg.type.heading, color = colors.wall)
    }
}
