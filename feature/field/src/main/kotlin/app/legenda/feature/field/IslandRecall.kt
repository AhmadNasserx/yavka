package app.legenda.feature.field

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.Panel
import app.legenda.core.design.PressButton
import app.legenda.core.design.QuietButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.StampMark
import app.legenda.core.design.Tone
import app.legenda.core.design.Waveform
import app.legenda.core.engine.text.SpeechScore
import app.legenda.feature.field.logic.FinishState
import app.legenda.feature.field.logic.IslandRehearsal

data class RecallState(
    val rehearsal: IslandRehearsal,
    val ru: List<String>,
    val en: List<String>,
    val cue: String,
    val speakOn: Boolean,
    val listening: Boolean,
    val level: Float,
    val score: SpeechScore?,
    val note: String?,
)

data class RecallActions(
    val onSpeak: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onShow: () -> Unit = {},
    val onRate: (Boolean) -> Unit = {},
    val onAdvance: () -> Unit = {},
)

/** Step 4 body: only the English and the cue are shown. The learner says each line, or shows it and rates it. */
@Composable
fun RecallBody(state: RecallState, modifier: Modifier = Modifier) {
    val rehearsal = state.rehearsal
    val index = rehearsal.current ?: return
    val recorded = rehearsal.currentRecorded
    val ru = state.ru.getOrElse(index) { "" }
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        FieldHeading("From memory")
        Caption("Line ${index + 1} of ${rehearsal.lineCount}. ${state.cue}")
        Spacer(Modifier.height(Lg.space.md))
        Panel {
            Text(state.en.getOrElse(index) { "" }, style = Lg.type.heading, color = Lg.colors.ink)
            if (recorded || rehearsal.revealed) {
                Spacer(Modifier.height(Lg.space.md))
                RussianText(ru, style = Lg.type.russian, color = Lg.colors.ink)
            }
            state.score?.let { score ->
                Spacer(Modifier.height(Lg.space.md))
                LiveLine("${score.percent}% heard")
                Caption(if (score.percent >= IslandRehearsal.PASS_PERCENT) "Managed. Well held." else "Not yet. The line is shown above.")
            }
            state.note?.let { LiveLine(it) }
        }
        Spacer(Modifier.height(Lg.space.md))
        when {
            state.listening -> {
                Waveform(level = state.level, active = true, modifier = Modifier.fillMaxWidth().height(56.dp))
                Caption("Listening. Say the line now.")
            }
            !recorded && state.speakOn && !rehearsal.revealed ->
                Caption("Legenda uses the microphone only while you say the line, to check it. Nothing is kept.")
            !state.speakOn && !recorded && !rehearsal.revealed ->
                Caption("Speech check is off. Show the line and rate yourself.")
        }
    }
}

@Composable
fun RecallBottom(state: RecallState, actions: RecallActions, lastLine: Boolean, requestMicrophone: () -> Unit) {
    PinnedBar {
        val rehearsal = state.rehearsal
        when {
            rehearsal.currentRecorded -> PressButton(
                text = if (lastLine) "See the summary" else "Next line",
                onClick = actions.onAdvance,
                icon = LgIcon.ARROW,
            )
            state.listening -> PressButton(text = "Stop", onClick = actions.onStop, tone = Tone.PLAIN, icon = LgIcon.CLOSE)
            rehearsal.revealed -> Column {
                PressButton(text = "Got it", onClick = { actions.onRate(true) }, icon = LgIcon.CHECK)
                Spacer(Modifier.height(Lg.space.xs))
                QuietButton(text = "Not yet", onClick = { actions.onRate(false) })
            }
            state.speakOn -> Column {
                PressButton(text = "Say it aloud", onClick = requestMicrophone, icon = LgIcon.MIC)
                Spacer(Modifier.height(Lg.space.xs))
                QuietButton(text = "Show the line", onClick = actions.onShow)
            }
            else -> PressButton(text = "Show the line", onClick = actions.onShow, icon = LgIcon.EYE)
        }
    }
}

/** Step 5 body: the summary and the owned mark. */
@Composable
fun DoneBody(
    managed: Int,
    lines: Int,
    owned: Boolean,
    onOwn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        FieldHeading("Rehearsed")
        Spacer(Modifier.height(Lg.space.md))
        Text("$managed of $lines", style = Lg.type.poster, color = Lg.colors.ink)
        LiveLine("lines came back from memory.")
        Caption(
            if (managed == lines) "Every line, from memory. You can say it in your sleep." else "Rehearse it again later. Lines come back faster each time.",
        )
        Spacer(Modifier.height(Lg.space.lg))
        if (owned) StampMark(text = "Owned", color = Lg.colors.good, tilt = -4f)
        Spacer(Modifier.height(Lg.space.md))
        if (owned) {
            QuietButton(text = "Take it back", onClick = onOwn)
        } else {
            PressButton(text = "I own this one", onClick = onOwn, icon = LgIcon.CHECK, tone = Tone.PLAIN)
        }
    }
}

@Composable
fun DoneBottom(finish: FinishState, onFinish: () -> Unit, onRetry: () -> Unit) {
    PinnedBar {
        when (finish) {
            FinishState.Idle -> PressButton(text = "Finish", onClick = onFinish, icon = LgIcon.ARROW)
            FinishState.Saving -> QuietButton(text = "Saving this rehearsal", onClick = {})
            is FinishState.Failed -> PressButton(text = "Try saving again", onClick = onRetry, tone = Tone.PLAIN)
            is FinishState.Done -> Unit
        }
    }
}
