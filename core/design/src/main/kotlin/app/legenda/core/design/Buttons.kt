package app.legenda.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

enum class Tone { TEAL, RED, MUSTARD, PLAIN }

@Composable
fun PressButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.TEAL,
    enabled: Boolean = true,
    icon: LgIcon? = null,
) {
    val colors = Lg.colors
    val (container, content) = when (tone) {
        Tone.TEAL -> colors.teal to colors.onTeal
        Tone.RED -> colors.red to colors.onRed
        Tone.MUSTARD -> colors.mustard to colors.onMustard
        Tone.PLAIN -> colors.raised to colors.ink
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = 48.dp),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
    ) {
        if (icon != null) {
            LgIconView(icon = icon, contentDescription = null, tint = content)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = Lg.type.bodyStrong)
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
            LgIconView(icon = icon, contentDescription = null, tint = Lg.colors.teal)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = Lg.type.bodyStrong, color = Lg.colors.teal)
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
    val size = if (large) 72.dp else 48.dp
    Row(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (playing) colors.mustard else colors.teal)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LgIconView(
            icon = LgIcon.SPEAKER,
            contentDescription = null,
            tint = if (playing) colors.onMustard else colors.onTeal,
            modifier = Modifier.size(size),
        )
    }
}
