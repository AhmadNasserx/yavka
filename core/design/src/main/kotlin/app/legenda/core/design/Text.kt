package app.legenda.core.design

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign

@Composable
fun RussianText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Lg.type.russian,
    color: Color = Lg.colors.ink,
    showStress: Boolean = LocalShowStress.current,
) {
    Text(
        text = if (showStress) text else text.replace("\u0301", ""),
        modifier = modifier,
        style = style,
        color = color,
    )
}

@Composable
fun LabelValue(label: String, value: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth()) {
        Text(label, style = Lg.type.body, color = Lg.colors.inkMuted, modifier = Modifier.weight(1f))
        Text(value, style = Lg.type.bodyStrong, color = Lg.colors.ink, textAlign = TextAlign.End)
    }
}
