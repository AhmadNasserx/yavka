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
import app.legenda.core.design.RussianText
import app.legenda.core.design.SpeakerButton
import app.legenda.core.design.VerdictSheet
import app.legenda.feature.games.cipher.CipherVerdict
import app.legenda.feature.games.cipher.DecodeItem
import app.legenda.feature.games.cipher.Quiz
import app.legenda.feature.games.cipher.QuizKind

/**
 * A quick test on calm paper: the prompt, a large centred subject, and the answers at the bottom where
 * the thumb reaches. The verdict sheet takes the place of the answers' tail and holds Continue.
 */
@Composable
fun QuizView(quiz: Quiz, verdict: CipherVerdict?, onChoose: (Int) -> Unit, onNext: () -> Unit) {
    val colors = Lg.colors
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Text(
            promptLabel(quiz.kind),
            style = Lg.type.label,
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Box(modifier = Modifier.heightIn(min = SUBJECT_MIN).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (verdict == null) {
                QuizSubject(quiz)
            } else {
                VerdictSheet(
                    visible = true,
                    correct = verdict.correct,
                    title = if (verdict.correct) "Yes, that one." else "Not that one.",
                    detail = verdictDetail(quiz, verdict),
                    onContinue = onNext,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
            quiz.choices.forEachIndexed { index, choice ->
                ChoiceCard(
                    text = choice.text,
                    state = choiceState(index, quiz.answer, verdict),
                    onClick = { onChoose(index) },
                    russian = choice.letter != null,
                )
            }
        }
    }
}

/** Reading a real word before any audio. The word plays after the answer. */
@Composable
fun DecodeView(item: DecodeItem, verdict: CipherVerdict?, onChoose: (Int) -> Unit, onNext: () -> Unit, onPlay: () -> Unit) {
    val colors = Lg.colors
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Text(
            "Read the word. What does it mean?",
            style = Lg.type.label,
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Box(modifier = Modifier.heightIn(min = SUBJECT_MIN).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (verdict == null) {
                RussianText(
                    item.word.ru,
                    style = Lg.type.russianHero.copy(fontSize = 44.sp, lineHeight = 54.sp),
                    color = colors.ink,
                )
            } else {
                VerdictSheet(
                    visible = true,
                    correct = verdict.correct,
                    title = if (verdict.correct) "Yes, that one." else "Not that one.",
                    detail = "${item.word.ru} means ${item.word.en}.",
                    onContinue = onNext,
                    extra = {
                        SpeakerButton(onClick = onPlay, contentDescription = "Play the word")
                    },
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
            item.choices.forEachIndexed { index, meaning ->
                ChoiceCard(
                    text = meaning,
                    state = choiceState(index, item.answer, verdict),
                    onClick = { onChoose(index) },
                )
            }
        }
    }
}

@Composable
private fun QuizSubject(quiz: Quiz) {
    val colors = Lg.colors
    if (quiz.kind == QuizKind.LETTER_TO_SOUND) {
        Text(
            "${quiz.target.upper} ${quiz.target.lower}",
            style = Lg.type.poster.copy(fontSize = 120.sp, lineHeight = 124.sp),
            color = colors.ink,
        )
    } else {
        Text(
            quiz.target.sound,
            style = Lg.type.title.copy(fontSize = 26.sp, lineHeight = 32.sp),
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = Lg.space.lg),
        )
    }
}

private fun promptLabel(kind: QuizKind): String = when (kind) {
    QuizKind.SOUND_TO_LETTER -> "Which letter makes this sound?"
    QuizKind.LETTER_TO_SOUND -> "What does this letter do?"
    QuizKind.TELL_APART -> "These look alike. Which one makes this sound?"
}

internal fun choiceState(index: Int, answer: Int, verdict: CipherVerdict?): ChoiceState = when {
    verdict == null -> ChoiceState.IDLE
    index == answer -> ChoiceState.CORRECT
    index == verdict.chosen -> ChoiceState.WRONG
    else -> ChoiceState.DIMMED
}

private fun verdictDetail(quiz: Quiz, verdict: CipherVerdict?): String? {
    if (verdict == null) return null
    if (verdict.correct) return quiz.explanation
    val note = quiz.choices[verdict.chosen].note
    val again = if (verdict.requeued) "We will ask this one again in a moment." else null
    return listOfNotNull(note.ifEmpty { null }, again).joinToString(" ").ifEmpty { null }
}

/** The least height the subject of a question gets; the answers sit below it. */
private val SUBJECT_MIN = 220.dp
