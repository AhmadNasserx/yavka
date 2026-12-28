package app.legenda.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun VerdictSheet(
    visible: Boolean,
    correct: Boolean,
    title: String,
    detail: String?,
    onContinue: () -> Unit,
) {
    if (!visible) return
    val colors = Lg.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (correct) colors.tealSoft else colors.redSoft)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = Lg.type.heading, color = if (correct) colors.tealEdge else colors.redEdge)
        if (detail != null) {
            Text(detail, style = Lg.type.body, color = colors.ink)
        }
        PressButton(
            text = "Continue",
            onClick = onContinue,
            tone = if (correct) Tone.TEAL else Tone.RED,
        )
    }
}
