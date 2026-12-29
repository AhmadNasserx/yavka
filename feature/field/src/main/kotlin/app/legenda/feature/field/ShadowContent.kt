package app.legenda.feature.field

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.legenda.core.design.ChoiceState
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LocalShowStress
import app.legenda.core.design.PressButton
import app.legenda.core.design.ProgressStrip
import app.legenda.core.design.PronunciationText
import app.legenda.core.design.QuietButton
import app.legenda.core.design.Tile
import app.legenda.core.design.Waveform
import app.legenda.core.engine.text.Ru
import app.legenda.core.engine.text.SpeechScore
import app.legenda.feature.field.logic.ShadowPlan

data class ShadowActions(
    val onListen: () -> Unit = {},
    val onAgain: () -> Unit = {},
    val onAlong: () -> Unit = {},
    val onSpokeAlong: () -> Unit = {},
    val onSayAlone: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onRate: (Float) -> Unit = {},
    val onNext: () -> Unit = {},
)

/** One phrase at a time, large and centred: listen, speak along with the moving word, then optionally say it alone. */
@Composable
fun ShadowBody(state: ShadowUi, actions: ShadowActions, modifier: Modifier = Modifier) {
    val sentence = state.current ?: return
    val total = state.phrases.size
    val context = LocalContext.current
    var asking by rememberSaveable { mutableStateOf(false) }
    val requestMic = rememberMicrophone(
        onGranted = {
            asking = false
            actions.onSayAlone()
        },
        onDenied = { asking = false },
    )
    Column(modifier = modifier.fillMaxSize().padding(horizontal = Lg.space.gutter, vertical = Lg.space.sm)) {
        Caption("Phrase ${state.index + 1} of $total")
        Spacer(Modifier.height(Lg.space.xs))
        ProgressStrip(progress = state.index / total.toFloat())
        Spacer(Modifier.height(Lg.space.md))
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(sentence.en, style = Lg.type.body, color = Lg.colors.inkMuted, textAlign = TextAlign.Center)
                Spacer(Modifier.height(Lg.space.md))
                Text(
                    text = phraseText(sentence.ru, state.highlight, state.score, LocalShowStress.current),
                    style = Lg.type.russianHero,
                    color = Lg.colors.ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                PronunciationText(
                    ru = sentence.ru,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
                state.score?.let { score ->
                    Spacer(Modifier.height(Lg.space.md))
                    ScoreNote(score)
                }
                state.micNote?.let { note ->
                    Spacer(Modifier.height(Lg.space.sm))
                    LiveLine(note)
                }
            }
        }
        if (asking) {
            MicrophoneAsk(onAllow = requestMic, onNotNow = { asking = false })
        } else {
            Controls(state, actions, onSayAlone = {
                if (hasMicrophone(context)) actions.onSayAlone() else asking = true
            })
        }
        Spacer(Modifier.height(Lg.space.md))
        RatePicker(state.rate, actions.onRate)
    }
}

/** The primary action, pinned at the bottom: the next phrase, or the finish after the last. */
@Composable
fun ShadowBottom(state: ShadowUi, actions: ShadowActions) {
    if (state.current == null) return
    PinnedBar {
        PressButton(
            text = if (state.index + 1 >= state.phrases.size) "Finish the run" else "Next phrase",
            onClick = actions.onNext,
            icon = LgIcon.ARROW,
        )
    }
}

@Composable
private fun RatePicker(rate: Float, onRate: (Float) -> Unit) {
    Caption("Speed")
    Spacer(Modifier.height(Lg.space.xs))
    Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.sm), modifier = Modifier.fillMaxWidth()) {
        ShadowPlan.RATES.forEach { option ->
            Tile(
                text = rateLabel(option),
                onClick = { onRate(option) },
                modifier = Modifier.weight(1f),
                state = if (option == rate) ChoiceState.SELECTED else ChoiceState.IDLE,
            )
        }
    }
}

private fun rateLabel(rate: Float): String = when (rate) {
    0.7f -> "0.7"
    0.85f -> "0.85"
    else -> "1.0"
}

@Composable
private fun ScoreNote(score: SpeechScore) {
    val missed = score.words.filter { !it.hit }.map { it.word }
    LiveLine("${score.percent}% of the words heard")
    if (missed.isNotEmpty()) {
        Caption("Missed: ${missed.joinToString(", ")}. Struck through in the phrase.")
    } else {
        Caption("Every word was heard. Hits are underlined.")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Controls(state: ShadowUi, actions: ShadowActions, onSayAlone: () -> Unit) {
    when (state.beat) {
        Beat.LISTENING -> QuietButton(text = "Again", onClick = actions.onAgain, icon = LgIcon.PLAY)
        Beat.READY, Beat.SCORED -> {
            PressButton(text = "Speak along", onClick = actions.onAlong, icon = LgIcon.PLAY, enabled = state.voiceReady)
            Spacer(Modifier.height(Lg.space.sm))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
                QuietButton(text = "Again", onClick = actions.onAgain, icon = LgIcon.PLAY)
                if (state.alongDone) {
                    QuietButton(text = "I said it along", onClick = actions.onSpokeAlong, icon = LgIcon.CHECK)
                }
                if (state.canSayAlone) {
                    QuietButton(text = "Say it alone", onClick = onSayAlone, icon = LgIcon.MIC)
                }
            }
        }
        Beat.ALONG -> QuietButton(text = "Stop", onClick = actions.onStop, icon = LgIcon.CLOSE)
        Beat.LISTENING_ALONE -> {
            Waveform(level = state.level, active = true, modifier = Modifier.fillMaxWidth().height(48.dp))
            QuietButton(text = "Stop", onClick = actions.onStop, icon = LgIcon.CLOSE)
        }
    }
}

/**
 * The phrase with the current word on a mustard block, and scored words underlined (heard) or struck through
 * (missed), so that colour is never the only signal.
 */
@Composable
fun phraseText(ru: String, highlight: Int, score: SpeechScore?, showStress: Boolean): AnnotatedString {
    val tokens = Ru.tokens(ru)
    val hits = score?.words?.takeIf { it.size == tokens.size }
    val colors = Lg.colors
    return buildAnnotatedString {
        tokens.forEachIndexed { index, token ->
            if (index > 0) append(" ")
            val hit = hits?.get(index)?.hit
            val text = if (showStress) token else Ru.strip(token)
            val style = when {
                index == highlight -> SpanStyle(fontWeight = FontWeight.SemiBold, background = colors.mustard, color = colors.onMustard)
                hit == true -> SpanStyle(textDecoration = TextDecoration.Underline, color = colors.good)
                hit == false -> SpanStyle(textDecoration = TextDecoration.LineThrough, color = colors.redEdge)
                else -> SpanStyle()
            }
            withStyle(style) { append(text) }
        }
    }
}
