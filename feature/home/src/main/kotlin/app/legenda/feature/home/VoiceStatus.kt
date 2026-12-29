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
    LifecycleResumeEffect(Unit) {
        audio.refresh()
        onPauseOrDispose { }
    }
    VoiceLine(status = status, showInstall = status == TtsStatus.MISSING_VOICE, modifier = modifier)
}

/**
 * For a screen that needs the voice: nothing while the voice is ready or being checked, otherwise the
 * line with an install action. It never refreshes the engine. A refresh on composition would turn
 * UNAVAILABLE into CHECKING, hide this notice and bring it back again. MainActivity refreshes on resume.
 */
@Composable
fun VoiceMissingNotice(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val audio = Audio.get(context.applicationContext)
    val status by audio.ttsStatus.collectAsStateWithLifecycle()
    if (status != TtsStatus.MISSING_VOICE && status != TtsStatus.UNAVAILABLE) return
    VoiceLine(status = status, showInstall = true, modifier = modifier)
}

/** The stateless part: a status line, an optional install action and a note when the installer is missing. */
@Composable
private fun VoiceLine(status: TtsStatus, showInstall: Boolean, modifier: Modifier) {
    val context = LocalContext.current
    val audio = Audio.get(context.applicationContext)
    var note by rememberSaveable { mutableStateOf<String?>(null) }
    val colors = Lg.colors
    val line = when (status) {
        TtsStatus.CHECKING -> "Checking the Russian voice."
        TtsStatus.READY -> "Russian voice ready."
        TtsStatus.MISSING_VOICE -> "The Russian voice is missing."
        TtsStatus.UNAVAILABLE -> "No speech engine here. You can still read and type."
    }
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(line, style = Lg.type.small, color = colors.ink, modifier = Modifier.weight(1f))
        if (showInstall) {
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
