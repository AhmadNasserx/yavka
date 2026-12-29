package app.legenda.feature.session

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import app.legenda.core.audio.Audio
import app.legenda.core.design.ChoiceState
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LgIconView
import app.legenda.core.design.LocalShowStress
import app.legenda.core.design.QuietButton
import app.legenda.core.design.Waveform
import app.legenda.core.engine.text.Ru

/** True when no Russian voice can speak: speaker and slow buttons are then hidden, leaving one install line. */
internal val LocalVoiceMissing = staticCompositionLocalOf { false }

/**
 * One exercise on calm paper. The instruction sits at the top, the [prompt] (the subject) is centred in the
 * free space above the [answer] part, which is pinned to the bottom. When the three do not fit, the whole
 * body scrolls.
 */
@Composable
internal fun ItemFrame(
    instruction: String,
    modifier: Modifier = Modifier,
    answer: @Composable ColumnScope.() -> Unit = {},
    prompt: @Composable ColumnScope.() -> Unit,
) {
    val voiceMissing = LocalVoiceMissing.current
    val context = LocalContext.current
    BoxWithConstraints(modifier.fillMaxSize()) {
        val fillPx = constraints.maxHeight.takeIf { it != Constraints.Infinity } ?: 0
        Layout(
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
                    Text(
                        text = instruction,
                        style = Lg.type.label,
                        color = Lg.colors.inkMuted,
                        modifier = Modifier.fillMaxWidth().semantics { heading() },
                    )
                    if (voiceMissing) VoiceMissing(onInstall = { installVoice(context) })
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Lg.space.md),
                ) {
                    prompt()
                }
                Column(verticalArrangement = Arrangement.spacedBy(Lg.space.lg)) {
                    answer()
                }
            },
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        ) { measurables, incoming ->
            val gutter = Lg.space.gutter.roundToPx()
            val pad = Lg.space.lg.roundToPx()
            val gap = Lg.space.lg.roundToPx()
            val width = incoming.maxWidth
            val inner = Constraints.fixedWidth(width - 2 * gutter)
            val head = measurables[0].measure(inner)
            val middle = measurables[1].measure(inner)
            val foot = measurables[2].measure(inner)
            val minContent = pad + head.height + gap + middle.height + gap + foot.height + pad
            val height = maxOf(fillPx, minContent)
            layout(width, height) {
                head.placeRelative(gutter, pad)
                val top = pad + head.height + gap
                val bottom = height - pad - foot.height - gap
                middle.placeRelative(gutter, top + maxOf(0, (bottom - top - middle.height) / 2))
                foot.placeRelative(gutter, height - pad - foot.height)
            }
        }
    }
}

/** The one quiet line shown when no Russian voice is installed, with the install action. */
@Composable
internal fun VoiceMissing(onInstall: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Lg.space.xs)) {
        Text("No Russian voice on this phone", style = Lg.type.small, color = Lg.colors.inkMuted)
        QuietButton(text = "Install a Russian voice", onClick = onInstall, icon = LgIcon.SPEAKER)
    }
}

/**
 * A large printed speaker for audio-only items, with a quiet waveform under it. The face is drawn from the
 * icon vector, so it stays crisp at any size. Tapping it plays the audio.
 */
@Composable
internal fun BigSpeaker(onPlay: () -> Unit) {
    val colors = Lg.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Lg.space.md)) {
        Box(
            modifier = Modifier
                .size(SPEAKER_SIZE)
                .clip(CircleShape)
                .background(colors.primary, CircleShape)
                .clickable(role = Role.Button, onClick = onPlay)
                .semantics { contentDescription = "Play" },
            contentAlignment = Alignment.Center,
        ) {
            LgIconView(icon = LgIcon.SPEAKER, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(56.dp))
        }
        Waveform(level = QUIET_LEVEL, modifier = Modifier.width(160.dp).height(32.dp))
    }
}

/** Russian text as the learner's setting shows it: with or without stress marks. */
@Composable
internal fun showRu(text: String): String = if (LocalShowStress.current) text else Ru.strip(text)

/** State of a choice once the item is answered: the right one, the chosen wrong one, the rest dimmed. */
internal fun choiceState(index: Int, answer: Int, chosen: Int?, answered: Boolean): ChoiceState = when {
    !answered -> ChoiceState.IDLE
    index == answer -> ChoiceState.CORRECT
    index == chosen -> ChoiceState.WRONG
    else -> ChoiceState.DIMMED
}

internal fun installVoice(context: Context) {
    runCatching { context.startActivity(Audio.get(context).installVoiceIntent()) }
}

private val SPEAKER_SIZE = 120.dp
private const val QUIET_LEVEL = 0.2f
