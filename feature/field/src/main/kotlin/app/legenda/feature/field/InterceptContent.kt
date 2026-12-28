package app.legenda.feature.field

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.legenda.core.audio.TtsStatus
import app.legenda.core.design.ChoiceCard
import app.legenda.core.design.ChoiceState
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterSheet
import app.legenda.core.design.PressButton
import app.legenda.core.design.QuietButton
import app.legenda.core.design.Tone
import app.legenda.core.design.stageColor
import app.legenda.core.engine.model.Line
import app.legenda.core.engine.model.Question
import app.legenda.feature.field.logic.FinishState
import app.legenda.feature.field.logic.InterceptAnswer
import app.legenda.feature.field.logic.InterceptSession

data class InterceptActions(
    val onListen: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onPlayLine: (Int) -> Unit = {},
    val onTranscript: () -> Unit = {},
    val onTranslations: (Boolean) -> Unit = {},
    val onAnswer: (Int) -> Unit = {},
    val onNext: () -> Unit = {},
    val onFinish: () -> Unit = {},
    val onRetrySave: () -> Unit = {},
)

private const val INTERCEPT_STAGE = 4

/** The radio on a blue poster, the questions on paper below it, then the typed transcript. */
@Composable
fun InterceptBody(
    state: InterceptUi,
    actions: InterceptActions,
    modifier: Modifier = Modifier,
) {
    val intercept = state.intercept ?: return
    val session = state.session ?: return
    val dark = Lg.colors.isDark
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Poster(ink = stageColor(INTERCEPT_STAGE, dark), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.lg, bottom = 44.dp)) {
                Text(intercept.title, style = Lg.type.poster, color = LocalContentColor.current)
                Spacer(Modifier.height(Lg.space.xs))
                Text(intercept.setting, style = Lg.type.body, color = LocalContentColor.current)
                Spacer(Modifier.height(Lg.space.lg))
                RadioSet(playing = state.playing, body = Lg.colors.primary)
                Spacer(Modifier.height(Lg.space.sm))
                Text(
                    listenNote(state),
                    style = Lg.type.small,
                    color = LocalContentColor.current,
                )
            }
        }
        PosterSheet(overlap = 20.dp, padding = PaddingValues(Lg.space.gutter)) {
            if (state.voice != TtsStatus.READY) {
                VoiceMissingPanel(
                    status = state.voice,
                    onTranscript = if (state.transcriptFirst) null else actions.onTranscript,
                )
                Spacer(Modifier.height(Lg.space.md))
            }
            if (!state.done) {
                QuestionBlock(intercept.questions, session, state, actions)
            } else {
                Spacer(Modifier.height(Lg.space.sm))
            }
            if (state.done || state.transcriptFirst) {
                TranscriptSheet(state, actions, intercept.lines)
            }
        }
    }
}

/** The one primary action for the intercept, pinned at the bottom of the screen. */
@Composable
fun InterceptBottom(state: InterceptUi, finish: FinishState, actions: InterceptActions) {
    PinnedBar {
        when {
            state.done -> when (finish) {
                FinishState.Idle -> PressButton(text = "Finish", onClick = actions.onFinish, icon = LgIcon.CHECK)
                FinishState.Saving -> QuietButton(text = "Saving this session", onClick = {})
                is FinishState.Failed -> PressButton(text = "Try saving again", onClick = actions.onRetrySave, tone = Tone.PLAIN)
                is FinishState.Done -> Unit
            }
            state.session?.currentAnswer != null -> PressButton(
                text = if ((state.session.cursor + 1) >= state.session.total) "See the transcript" else "Next question",
                onClick = actions.onNext,
            )
            state.playing -> PressButton(text = "Stop", onClick = actions.onStop, tone = Tone.PLAIN, icon = LgIcon.CLOSE)
            state.voice == TtsStatus.READY -> PressButton(
                text = if (state.playedOnce) "Listen again" else "Listen",
                onClick = actions.onListen,
                icon = LgIcon.RADIO,
            )
            else -> Unit
        }
    }
}

private fun listenNote(state: InterceptUi): String = when {
    state.playing -> "Listening through the static."
    state.voiceCount == 1 && state.voice == TtsStatus.READY ->
        "One Russian voice on this device, so the second speaker is a little faster."
    state.voice == TtsStatus.READY -> "Two speakers, no text. Listen first."
    else -> "No text here. Listen once a voice is installed, or read the transcript."
}

@Composable
private fun QuestionBlock(
    questions: List<Question>,
    session: InterceptSession,
    state: InterceptUi,
    actions: InterceptActions,
) {
    PanelTitle("Questions")
    if (!state.canAnswer && !state.transcriptFirst) {
        questions.forEachIndexed { index, question ->
            Text("${index + 1}. ${question.q}", style = Lg.type.body, color = Lg.colors.ink)
            Spacer(Modifier.height(Lg.space.xs))
        }
        Caption("Listen to the exchange, then answer each question.")
        return
    }
    val current = session.current ?: return
    val answer = session.currentAnswer
    Caption("Question ${session.cursor + 1} of ${session.total}")
    Spacer(Modifier.height(Lg.space.xs))
    Text(current.q, style = Lg.type.bodyStrong, color = Lg.colors.ink)
    Spacer(Modifier.height(Lg.space.sm))
    current.choices.forEachIndexed { index, choice ->
        ChoiceCard(
            text = choice,
            state = choiceState(index, current.answer, answer),
            onClick = { actions.onAnswer(index) },
        )
        Spacer(Modifier.height(Lg.space.sm))
    }
    if (answer != null) {
        val text = if (answer.correct) "Right." else "Not quite. The answer is: ${current.choices[current.answer]}."
        LiveLine(text, color = verdictColor(answer.correct, Lg.colors))
    }
    Spacer(Modifier.height(Lg.space.lg))
}

private fun choiceState(index: Int, correct: Int, answer: InterceptAnswer?): ChoiceState = when {
    answer == null -> ChoiceState.IDLE
    index == answer.chosen && answer.correct -> ChoiceState.CORRECT
    index == answer.chosen -> ChoiceState.WRONG
    index == correct -> ChoiceState.CORRECT
    else -> ChoiceState.DIMMED
}

@Composable
private fun TranscriptSheet(state: InterceptUi, actions: InterceptActions, lines: List<Line>) {
    PanelTitle(if (state.done) "Transcript" else "Transcript, without the voices")
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("Show translations", style = Lg.type.bodyStrong, color = Lg.colors.ink)
        Switch(
            checked = state.translations,
            onCheckedChange = actions.onTranslations,
            colors = SwitchDefaults.colors(checkedTrackColor = Lg.colors.primary),
        )
    }
    Spacer(Modifier.height(Lg.space.sm))
    Transcript(
        lines = lines,
        translations = state.translations,
        playingLine = state.playingLine,
        canPlay = state.voiceReady,
        onPlay = actions.onPlayLine,
    )
}
