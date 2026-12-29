package app.legenda.feature.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import app.legenda.core.audio.TtsStatus
import app.legenda.core.design.ChoiceCard
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.PronunciationText
import app.legenda.core.design.QuietButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.SpeakerButton
import app.legenda.core.engine.session.Exercise

/** A column of answers. Choices lock at once: after the first tap [outcome] is set and taps are ignored. */
@Composable
internal fun ChoiceList(
    choices: List<String>,
    answer: Int,
    outcome: Outcome?,
    russian: Boolean,
    onChoose: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
        choices.forEachIndexed { index, text ->
            ChoiceCard(
                text = if (russian) showRu(text) else text,
                state = choiceState(index, answer, outcome?.chosen, outcome != null),
                onClick = { onChoose(index) },
                modifier = Modifier.fillMaxWidth(),
                russian = russian,
            )
        }
    }
}

/** Play, and slow play, for one Russian text. Hidden when no voice is installed. */
@Composable
internal fun PlayRow(text: String, onPlay: (String, Boolean) -> Unit, large: Boolean = true) {
    if (LocalVoiceMissing.current) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Lg.space.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SpeakerButton(onClick = { onPlay(text, false) }, large = large, contentDescription = "Play")
        QuietButton(text = "Slow", onClick = { onPlay(text, true) }, icon = LgIcon.SLOW)
    }
}

@Composable
internal fun MeaningItem(
    item: Exercise.PickMeaning,
    outcome: Outcome?,
    onChoose: (Int) -> Unit,
    onPlay: (String, Boolean) -> Unit,
) {
    ItemFrame(
        instruction = "What does it mean?",
        answer = { ChoiceList(item.choices, item.answer, outcome, russian = false, onChoose = onChoose) },
        prompt = {
            FitText(showRu(item.word.ru), Lg.type.russianHero, Lg.colors.ink, maxSp = PROMPT_WORD_SP, minSp = PROMPT_WORD_MIN_SP)
            PronunciationText(ru = item.word.ru, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            PlayRow(item.word.ru, onPlay)
        },
    )
}

@Composable
internal fun RussianChoiceItem(
    item: Exercise.PickRussian,
    outcome: Outcome?,
    onChoose: (Int) -> Unit,
) {
    ItemFrame(
        instruction = "Pick the Russian word.",
        answer = { ChoiceList(item.choices, item.answer, outcome, russian = true, onChoose = onChoose) },
        prompt = { EnglishPrompt(item.word.en) },
    )
}

/** Audio only while a voice is installed; without one the Russian text is shown instead. */
@Composable
internal fun ListenItem(
    item: Exercise.ListenPick,
    outcome: Outcome?,
    ttsStatus: TtsStatus,
    onChoose: (Int) -> Unit,
    onPlay: (String, Boolean) -> Unit,
) {
    ItemFrame(
        instruction = "Listen and pick the word.",
        answer = { ChoiceList(item.choices, item.answer, outcome, russian = true, onChoose = onChoose) },
        prompt = {
            if (ttsStatus == TtsStatus.MISSING_VOICE || ttsStatus == TtsStatus.UNAVAILABLE) {
                FitText(showRu(item.word.ru), Lg.type.russianHero, Lg.colors.ink, maxSp = PROMPT_WORD_SP, minSp = PROMPT_WORD_MIN_SP)
            } else {
                BigSpeaker(onPlay = { onPlay(item.word.ru, false) })
                QuietButton(text = "Slow", onClick = { onPlay(item.word.ru, true) }, icon = LgIcon.SLOW)
            }
        },
    )
}

@Composable
internal fun ClozeItem(
    item: Exercise.Cloze,
    outcome: Outcome?,
    onChoose: (Int) -> Unit,
    onPlay: (String, Boolean) -> Unit,
) {
    val before = showRu(item.before)
    val after = showRu(item.after)
    val gap = if (outcome == null) "______" else showRu(item.choices[item.answer])
    val colors = Lg.colors
    val line = buildAnnotatedString {
        append(before)
        withStyle(SpanStyle(color = if (outcome == null) colors.ink else colors.good, fontWeight = FontWeight.SemiBold, textDecoration = TextDecoration.Underline)) {
            append(gap)
        }
        append(after)
    }
    ItemFrame(
        instruction = "Fill the gap.",
        answer = { ChoiceList(item.choices, item.answer, outcome, russian = true, onChoose = onChoose) },
        prompt = {
            EnglishPrompt(item.sentence.en)
            FitText(line, Lg.type.russianHero, colors.ink, maxSp = SENTENCE_SP, minSp = SENTENCE_MIN_SP, maxLines = 2)
            PlayRow(item.sentence.ru, onPlay)
        },
    )
}

/** An English prompt in title type, centred. */
@Composable
internal fun EnglishPrompt(text: String) {
    Text(
        text = text,
        style = Lg.type.title.copy(textAlign = TextAlign.Center),
        color = Lg.colors.ink,
        modifier = Modifier.fillMaxWidth(),
    )
}

private const val PROMPT_WORD_SP = 48
private const val PROMPT_WORD_MIN_SP = 28
private const val SENTENCE_SP = 34
private const val SENTENCE_MIN_SP = 22
