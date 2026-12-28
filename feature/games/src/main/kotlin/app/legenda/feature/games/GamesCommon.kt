package app.legenda.feature.games

import android.content.ActivityNotFoundException
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.legenda.core.audio.Audio
import app.legenda.core.audio.TtsStatus
import app.legenda.core.design.Lg
import app.legenda.core.design.LgColors
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LgIconView
import app.legenda.core.design.Panel
import app.legenda.core.design.PressButton
import app.legenda.core.design.QuietButton
import app.legenda.core.design.Tone
import app.legenda.feature.games.logic.FinishState

@Composable
internal fun GameHeading(text: String, modifier: Modifier = Modifier, color: Color = Lg.colors.ink) {
    Text(text = text, style = Lg.type.heading, color = color, modifier = modifier.semantics { heading() })
}

@Composable
internal fun Caption(text: String, modifier: Modifier = Modifier, color: Color = Lg.colors.inkMuted) {
    Text(text = text, style = Lg.type.small, color = color, modifier = modifier)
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

/** A calm panel for loading and failure states: a sentence and what to do next. */
@Composable
internal fun CalmPanel(
    title: String,
    body: String,
    modifier: Modifier = Modifier.gutter(),
    primary: String? = null,
    onPrimary: () -> Unit = {},
    secondary: String? = null,
    onSecondary: () -> Unit = {},
) {
    Panel(modifier = modifier) {
        GameHeading(title)
        Spacer(Modifier.height(Lg.space.xs))
        Text(body, style = Lg.type.body, color = Lg.colors.ink)
        if (primary != null) {
            Spacer(Modifier.height(Lg.space.md))
            PressButton(text = primary, onClick = onPrimary)
        }
        if (secondary != null) QuietButton(text = secondary, onClick = onSecondary)
    }
}

/** Shown when speech cannot be heard: the learner can install a Russian voice. */
@Composable
internal fun VoiceMissingPanel(status: TtsStatus, modifier: Modifier = Modifier) {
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
        TtsStatus.UNAVAILABLE -> "Speech is not available on this device. Install a Russian voice in the system settings to hear this game."
        else -> "This device has no Russian voice. Install one to hear this game."
    }
    Panel(modifier = modifier) {
        Text(body, style = Lg.type.body, color = Lg.colors.ink)
        if (status != TtsStatus.CHECKING) {
            Spacer(Modifier.height(Lg.space.md))
            PressButton(text = "Install voice", onClick = install, tone = Tone.PLAIN)
        }
    }
}

/** Lives as small printed squares: gold while kept, line colour when lost, and said in words. */
@Composable
internal fun LivesRow(lives: Int, max: Int, modifier: Modifier = Modifier, lost: Color = Lg.colors.line) {
    val word = if (lives == 1) "1 life left" else "$lives lives left"
    Row(
        modifier = modifier.semantics { contentDescription = word },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(max) { i ->
            LgIconView(
                icon = LgIcon.MATCH,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = if (i < lives) Lg.colors.mustard else lost,
            )
            Spacer(Modifier.width(Lg.space.xs))
        }
    }
}

/** Saving state of a finished game, with a retry when the save failed. */
@Composable
internal fun FinishPanel(finish: FinishState, onRetry: () -> Unit, onExit: () -> Unit) {
    when (finish) {
        is FinishState.Failed -> CalmPanel(
            title = "This game did not save",
            body = finish.message,
            primary = "Try again",
            onPrimary = onRetry,
            secondary = "Leave without saving",
            onSecondary = onExit,
        )
        else -> Caption("Saving this game.", Modifier.gutter())
    }
}

/** Holds the pinned action of a screen, with air around it. */
@Composable
internal fun PinnedBar(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.md),
        content = content,
    )
}

/** Ink for right and wrong: the brighter tone on dark, so both read on the soft fills. */
internal fun verdictColor(correct: Boolean, colors: LgColors): Color = when {
    correct && colors.isDark -> colors.good
    correct -> colors.goodEdge
    colors.isDark -> colors.red
    else -> colors.redEdge
}

internal fun Modifier.gutter(): Modifier = this.padding(horizontal = Lg.space.gutter)
