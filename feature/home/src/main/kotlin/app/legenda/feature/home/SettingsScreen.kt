package app.legenda.feature.home

import android.app.Application
import android.content.ActivityNotFoundException
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.legenda.core.audio.Audio
import app.legenda.core.audio.TtsStatus
import app.legenda.core.data.AppGraph
import app.legenda.core.data.AppSettings
import app.legenda.core.design.ChoiceState
import app.legenda.core.design.Lg
import app.legenda.core.design.Panel
import app.legenda.core.design.PressButton
import app.legenda.core.design.QuietButton
import app.legenda.core.design.Screen
import app.legenda.core.design.Tile
import app.legenda.core.design.Tone
import kotlinx.coroutines.launch

private val GOALS = listOf(20 to "5 min", 40 to "10 min", 70 to "15 min", 110 to "25 min")
private val RATES = listOf(0.8f to "Slower", 1f to "Normal", 1.2f to "Faster")
private val THEMES = listOf("system" to "System", "light" to "Light", "dark" to "Dark")

/** Settings on plain paper: grouped panels, one control per row, and a confirmed reset at the bottom. */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val graph = AppGraph.get(application)
    val audio = Audio.get(application)
    val scope = rememberCoroutineScope()
    val settings by graph.settings.settings.collectAsState(initial = null)
    val voice by audio.ttsStatus.collectAsState()
    var confirmReset by remember { mutableStateOf(false) }
    val change: ((AppSettings) -> AppSettings) -> Unit = { transform -> scope.launch { graph.settings.update(transform) } }

    Screen(title = "Settings", onBack = onBack) { padding ->
        val current = settings
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Lg.space.gutter, vertical = Lg.space.md),
            verticalArrangement = Arrangement.spacedBy(Lg.space.lg),
        ) {
            if (current == null) {
                LoadingPlaceholder()
                return@Column
            }
            Group("Daily goal") {
                Picks(GOALS, current.dailyGoalXp) { goal -> change { it.copy(dailyGoalXp = goal) } }
            }
            Group("Reminder") {
                Toggle("Remind me each day", current.remindersOn) { on -> change { it.copy(remindersOn = on) } }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("At ${"%02d".format(current.reminderHour)}:00", style = Lg.type.bodyStrong, color = Lg.colors.ink, modifier = Modifier.weight(1f))
                    Tile(text = "Earlier", onClick = { change { it.copy(reminderHour = (it.reminderHour + 23) % 24) } })
                    Spacer(Modifier.width(Lg.space.sm))
                    Tile(text = "Later", onClick = { change { it.copy(reminderHour = (it.reminderHour + 1) % 24) } })
                }
            }
            Group("Practice") {
                Toggle("Speaking exercises", current.speaking) { on -> change { it.copy(speaking = on) } }
                Toggle("Sounds", current.sounds) { on -> change { it.copy(sounds = on) } }
                Toggle("Haptics", current.haptics) { on -> change { it.copy(haptics = on) } }
                Toggle("Stress marks", current.stressMarks) { on -> change { it.copy(stressMarks = on) } }
                Toggle("Tab names in Russian", current.immersion) { on -> change { it.copy(immersion = on) } }
            }
            Group("Russian voice") {
                Text("Speed", style = Lg.type.label, color = Lg.colors.inkMuted)
                Picks(RATES, current.speechRate) { rate -> change { it.copy(speechRate = rate) } }
                Spacer(Modifier.height(Lg.space.sm))
                Text(
                    when (voice) {
                        TtsStatus.READY -> "A Russian voice is installed."
                        TtsStatus.CHECKING -> "Checking the Russian voice."
                        TtsStatus.MISSING_VOICE -> "No Russian voice yet. Install one to hear the course."
                        TtsStatus.UNAVAILABLE -> "Speech is not available on this device."
                    },
                    style = Lg.type.body,
                    color = Lg.colors.ink,
                )
                if (voice == TtsStatus.MISSING_VOICE || voice == TtsStatus.UNAVAILABLE) {
                    QuietButton(text = "Install a Russian voice", onClick = {
                        try {
                            context.startActivity(audio.installVoiceIntent())
                        } catch (_: ActivityNotFoundException) {
                            Unit
                        }
                    })
                }
            }
            Group("Theme") {
                Picks(THEMES, current.theme) { theme -> change { it.copy(theme = theme) } }
            }
            Group("About") {
                Text(
                    "Legenda uses the fonts Rubik, Oswald and Marck Script under the SIL Open Font License 1.1. " +
                        "Speech uses the voices installed on this device; nothing you say is recorded or kept.",
                    style = Lg.type.body,
                    color = Lg.colors.ink,
                )
            }
            PressButton(text = "Reset progress", onClick = { confirmReset = true }, tone = Tone.RED)
            Spacer(Modifier.height(Lg.space.lg))
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = Lg.colors.surface,
            title = { Text("Reset all progress?", style = Lg.type.heading, color = Lg.colors.ink) },
            text = { Text("Words, streak, XP and labels go back to zero. This cannot be undone.", style = Lg.type.body, color = Lg.colors.ink) },
            confirmButton = {
                QuietButton(text = "Reset", onClick = {
                    confirmReset = false
                    scope.launch { graph.progress.reset() }
                })
            },
            dismissButton = { QuietButton(text = "Keep it", onClick = { confirmReset = false }) },
        )
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column {
        Text(title, style = Lg.type.heading, color = Lg.colors.ink, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(Lg.space.sm))
        Panel(padding = PaddingValues(Lg.space.lg)) { content() }
    }
}

@Composable
private fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Lg.type.body, color = Lg.colors.ink, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Lg.colors.primary, checkedThumbColor = Lg.colors.onPrimary),
        )
    }
}

/** A row of tiles where the chosen one shows as selected. */
@Composable
private fun <T> Picks(options: List<Pair<T, String>>, chosen: T, onPick: (T) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
        options.forEach { (value, label) ->
            Tile(
                text = label,
                onClick = { onPick(value) },
                modifier = Modifier.weight(1f),
                state = if (value == chosen) ChoiceState.SELECTED else ChoiceState.IDLE,
            )
        }
    }
}
