package app.legenda.feature.field

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.core.content.ContextCompat
import app.legenda.core.audio.Audio
import app.legenda.core.audio.TtsStatus
import app.legenda.core.design.Lg
import app.legenda.core.design.LgColors
import app.legenda.core.design.Panel
import app.legenda.core.design.PressButton
import app.legenda.core.design.ProgressStrip
import app.legenda.core.design.QuietButton
import app.legenda.core.design.Tone

@Composable
internal fun FieldHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = Lg.type.heading,
        color = Lg.colors.ink,
        modifier = modifier.semantics { heading() },
    )
}

/** A heading inside a panel, with air under it. */
@Composable
internal fun PanelTitle(text: String) {
    FieldHeading(text)
    Spacer(Modifier.height(Lg.space.xs))
}

@Composable
internal fun Caption(text: String, modifier: Modifier = Modifier) {
    Text(text = text, style = Lg.type.small, color = Lg.colors.inkMuted, modifier = modifier)
}

/** Feedback that screen readers announce when it changes. Colour is never its only signal. */
@Composable
internal fun LiveLine(text: String, modifier: Modifier = Modifier, color: Color = Lg.colors.ink) {
    Text(
        text = text,
        style = Lg.type.bodyStrong,
        color = color,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** A calm panel for loading and failure states. No spinners: a sentence and what to do next. */
@Composable
internal fun CalmPanel(
    title: String,
    body: String,
    primary: String? = null,
    onPrimary: () -> Unit = {},
    secondary: String? = null,
    onSecondary: () -> Unit = {},
    modifier: Modifier = Modifier.gutter(),
) {
    Panel(modifier = modifier) {
        PanelTitle(title)
        Text(body, style = Lg.type.body, color = Lg.colors.ink)
        if (primary != null) {
            Spacer(Modifier.height(Lg.space.md))
            PressButton(text = primary, onClick = onPrimary)
        }
        if (secondary != null) QuietButton(text = secondary, onClick = onSecondary)
    }
}

/** Shown when speech cannot be heard. The learner can install a voice or carry on from the text. */
@Composable
internal fun VoiceMissingPanel(status: TtsStatus, onTranscript: (() -> Unit)? = null) {
    val context = LocalContext.current
    val install: () -> Unit = {
        try {
            context.startActivity(Audio.get(context).installVoiceIntent())
        } catch (_: ActivityNotFoundException) {
            Unit
        }
    }
    val body = when (status) {
        TtsStatus.CHECKING -> "Checking the Russian voice."
        TtsStatus.UNAVAILABLE -> "Speech is not available on this device. Install a Russian voice in the system settings, or carry on from the text."
        else -> "This device has no Russian voice. Install one to hear the lines, or carry on from the text."
    }
    Panel {
        Text(body, style = Lg.type.body, color = Lg.colors.ink)
        if (status != TtsStatus.CHECKING) {
            Spacer(Modifier.height(Lg.space.md))
            PressButton(text = "Install voice", onClick = install, tone = Tone.PLAIN)
        }
        if (onTranscript != null && status != TtsStatus.CHECKING) {
            QuietButton(text = "Work from the text", onClick = onTranscript)
        }
    }
}

@Composable
internal fun StepStrip(labels: List<String>, current: Int, modifier: Modifier = Modifier) {
    val safeIndex = current.coerceIn(0, labels.lastIndex.coerceAtLeast(0))
    Column(modifier = modifier.fillMaxWidth()) {
        Caption("Step ${safeIndex + 1} of ${labels.size}: ${labels.getOrElse(safeIndex) { "" }}")
        Spacer(Modifier.height(Lg.space.xs))
        ProgressStrip(progress = (safeIndex + 1f) / labels.size)
    }
}

@Composable
internal fun LeaveDialog(
    title: String,
    body: String,
    confirm: String,
    dismiss: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = Lg.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.ink,
        title = { Text(title, style = Lg.type.heading, color = colors.ink) },
        text = { Text(body, style = Lg.type.body, color = colors.ink) },
        confirmButton = { QuietButton(text = confirm, onClick = onConfirm) },
        dismissButton = { QuietButton(text = dismiss, onClick = onDismiss) },
    )
}

/** Asks for the microphone in context: the caller shows its reason first, then calls the returned function. */
@Composable
internal fun rememberMicrophone(onGranted: () -> Unit, onDenied: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val granted by rememberUpdatedState(onGranted)
    val denied by rememberUpdatedState(onDenied)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { result ->
        if (result) granted() else denied()
    }
    return {
        if (hasMicrophone(context)) granted() else launcher.launch(Manifest.permission.RECORD_AUDIO)
    }
}

@Composable
internal fun MicrophoneAsk(onAllow: () -> Unit, onNotNow: () -> Unit) {
    Panel {
        Text(
            "Legenda uses the microphone only while you speak, to check your Russian. Nothing is recorded or kept.",
            style = Lg.type.body,
            color = Lg.colors.ink,
        )
        Spacer(Modifier.height(Lg.space.md))
        PressButton(text = "Allow microphone", onClick = onAllow)
        QuietButton(text = "Not now", onClick = onNotNow)
    }
}

internal fun hasMicrophone(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

/** Ink for right and wrong words: the brighter tone on dark, so both read on the soft fills. */
internal fun verdictColor(correct: Boolean, colors: LgColors): Color = when {
    correct && colors.isDark -> colors.good
    correct -> colors.goodEdge
    colors.isDark -> colors.red
    else -> colors.redEdge
}

/** Whether speech can be used for this exercise: the setting is on and the device can recognise speech. */
internal fun speechAvailable(speakingOn: Boolean, audio: Audio): Boolean = speakingOn && audio.canRecognize

/** Holds the pinned action of a screen, with air around it. */
@Composable
internal fun PinnedBar(content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.md), content = content)
}

internal fun Modifier.gutter(): Modifier = this.padding(horizontal = Lg.space.gutter)
