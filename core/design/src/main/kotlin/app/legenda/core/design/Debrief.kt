package app.legenda.core.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.legenda.core.engine.progress.SessionReward
import app.legenda.core.engine.progress.SessionResult

@Composable
fun DebriefContent(result: SessionResult, reward: SessionReward, onContinue: () -> Unit) {
    val colors = Lg.colors
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Debrief", style = Lg.type.title, color = colors.ink)
        Text("${result.correct} of ${result.total} correct", style = Lg.type.body, color = colors.ink)
        Text("+${reward.xp} XP", style = Lg.type.heading, color = colors.teal)
        PressButton(text = "Continue", onClick = onContinue)
    }
}
