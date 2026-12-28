package app.legenda.feature.home

import android.content.ActivityNotFoundException
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.legenda.core.audio.Audio
import app.legenda.core.audio.TtsStatus
import app.legenda.core.design.Lg
import app.legenda.core.design.QuietButton

/** The Russian voice in one line. A missing voice comes with its install action. Asks again on resume. */
@Composable
fun VoiceStatus(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val audio = Audio.get(context.applicationContext)
    val status by audio.ttsStatus.collectAsStateWithLifecycle()
    var note by rememberSaveable { mutableStateOf<String?>(null) }
    LifecycleResumeEffect(Unit) {
        audio.refresh()
        onPauseOrDispose { }
    }
    val colors = Lg.colors
    val line = when (status) {
        TtsStatus.CHECKING -> "Checking the Russian voice."
        TtsStatus.READY -> "Russian voice ready."
        TtsStatus.MISSING_VOICE -> "The Russian voice is missing."
        TtsStatus.UNAVAILABLE -> "No speech engine here. You can still read and type."
    }
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(line, style = Lg.type.small, color = colors.ink, modifier = Modifier.weight(1f))
        if (status == TtsStatus.MISSING_VOICE) {
            QuietButton(
                text = "Install",
                onClick = {
                    try {
                        context.startActivity(audio.installVoiceIntent())
                        note = null
                    } catch (_: ActivityNotFoundException) {
                        note = "This device cannot open the voice installer. Add a Russian voice in the system speech settings."
                    }
                },
            )
        }
    }
    note?.let { Text(it, style = Lg.type.small, color = colors.inkMuted) }
}
