package app.legenda.feature.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.legenda.core.design.ChoiceCard
import app.legenda.core.design.ChoiceState
import app.legenda.core.design.Lg
import app.legenda.core.design.SpeakerButton
import app.legenda.core.design.VerdictSheet
import app.legenda.feature.games.tray.TrayQuestionKind

/**
 * One question on calm paper. "Which one is gone" shows what is left with no words; "What is this
 * called" shows the emoji alone; "Which was on the tray" keeps the tray under its cloth. The right
 * word is shown, spoken and translated after every answer.
 */
@Composable
fun TrayQuestions(ui: TrayUi, onAnswer: (Int) -> Unit, onNext: () -> Unit, onReplay: () -> Unit) {
    val round = ui.round ?: return
    val question = ui.question ?: return
    val gone = question.kind == TrayQuestionKind.GONE
    val answered = ui.phase == TrayPhase.REVEAL && ui.outcome != null
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = Lg.space.gutter, vertical = Lg.space.md),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        TrayHeader(ui)
        Text(
            promptFor(question.kind),
            style = Lg.type.heading,
            color = Lg.colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Box(modifier = Modifier.heightIn(min = SUBJECT_MIN).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (answered) {
                VerdictSheet(
                    visible = true,
                    correct = ui.outcome?.correct == true,
                    title = if (ui.outcome?.correct == true) "Yes, that one." else "Not that one.",
                    detail = "${question.target.ru} is ${question.target.en}.",
                    onContinue = onNext,
                    extra = {
                        SpeakerButton(onClick = onReplay, contentDescription = "Play the word")
                    },
                )
            } else when (question.kind) {
                TrayQuestionKind.NAME -> Text(
                    question.target.emoji,
                    style = Lg.type.poster.copy(fontSize = 120.sp, lineHeight = 124.sp),
                )
                TrayQuestionKind.GONE -> TrayTable(
                    items = round.items.filter { it != question.target },
                    showWords = false,
                    covered = false,
                    onTap = {},
                )
                TrayQuestionKind.PICK -> TrayTable(
                    items = round.items,
                    showWords = false,
                    covered = true,
                    onTap = {},
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
            question.choices.forEachIndexed { index, choice ->
                ChoiceCard(
                    text = choice.ru,
                    state = optionState(index, question.answer, ui.chosen),
                    onClick = { onAnswer(index) },
                    russian = true,
                )
            }
        }
    }
}

private fun promptFor(kind: TrayQuestionKind): String = when (kind) {
    TrayQuestionKind.GONE -> "Which one is gone?"
    TrayQuestionKind.PICK -> "Which of these was on the tray?"
    TrayQuestionKind.NAME -> "What is this called?"
}

private fun optionState(index: Int, answer: Int, chosen: Int?): ChoiceState = when {
    chosen == null -> ChoiceState.IDLE
    index == answer -> ChoiceState.CORRECT
    index == chosen -> ChoiceState.WRONG
    else -> ChoiceState.DIMMED
}

/** The least height the subject of a question gets; the answers sit below it. */
private val SUBJECT_MIN = 220.dp
