package app.legenda.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.legenda.core.data.CardInfo
import app.legenda.core.design.CursiveText
import app.legenda.core.design.LabelValue
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.Poster
import app.legenda.core.design.PronunciationText
import app.legenda.core.design.QuietButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.SpeakerButton
import app.legenda.core.engine.model.Sentence
import app.legenda.feature.home.logic.ArchiveRules

/** The word sheet: a black poster head with the hero word and play buttons, details on paper below. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordSheet(
    card: CardInfo,
    nowMillis: Long,
    examples: suspend () -> List<Sentence>,
    onSpeak: (String, Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val samples by produceState<List<Sentence>?>(initialValue = null, key1 = card.word.id) { value = examples() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Lg.colors.surface,
        contentColor = Lg.colors.ink,
    ) {
        WordSheetContent(card = card, nowMillis = nowMillis, samples = samples, onSpeak = onSpeak, onDismiss = onDismiss)
    }
}

/** The sheet's content without the sheet, so it can be shown and tested on its own. */
@Composable
fun WordSheetContent(
    card: CardInfo,
    nowMillis: Long,
    samples: List<Sentence>?,
    onSpeak: (String, Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = Lg.colors
    val word = card.word
    val next = ArchiveRules.nextReviewPhrase(ArchiveRules.dayDelta(card.state.due, nowMillis))
    val level = ArchiveRules.strength(card.state)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        Poster(
            ink = colors.primary,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.lg, bottom = Lg.space.xl),
                verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
            ) {
                RussianText(word.ru, style = Lg.type.russianHero, color = LocalContentColor.current)
                CursiveText(word.ru, color = LocalContentColor.current)
                PronunciationText(ru = word.ru, style = Lg.type.bodyStrong, color = LocalContentColor.current)
                Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.xl), verticalAlignment = Alignment.Bottom) {
                    PlayWithLabel(label = "Normal") {
                        SpeakerButton(onClick = { onSpeak(word.ru, 1f) }, contentDescription = "Play at normal speed")
                    }
                    PlayWithLabel(label = "Slow") {
                        SpeakerButton(onClick = { onSpeak(word.ru, SLOW_RATE) }, contentDescription = "Play slowly")
                    }
                }
            }
        }
        Column(
            modifier = Modifier.padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.lg, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(Lg.space.md),
        ) {
            VoiceMissingNotice()
            LabelValue("Meaning", word.en)
            word.gender?.let { LabelValue("Gender", genderName(it)) }
            word.pair?.let { LabelValue("Partner verb", it) }
            word.hint?.let { Text(it, style = Lg.type.body, color = colors.ink) }
            samples?.takeIf { it.isNotEmpty() }?.let { list ->
                Text("In sentences", style = Lg.type.heading, color = colors.ink)
                list.forEach { sentence ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Lg.space.xs)) {
                            RussianText(sentence.ru, style = Lg.type.body, color = colors.ink)
                            PronunciationText(ru = sentence.ru)
                            Text(sentence.en, style = Lg.type.small, color = colors.inkMuted)
                        }
                        SpeakerButton(
                            onClick = { onSpeak(sentence.ru, 1f) },
                            contentDescription = "Play sentence: ${sentence.en}",
                        )
                    }
                }
            }
            LabelValue(
                "Strength",
                "${ArchiveRules.strengthName(level).replaceFirstChar { it.uppercase() }}, $level of ${ArchiveRules.STRENGTH_STEPS}",
            )
            LabelValue("Next review", next)
            QuietButton(text = "Close", onClick = onDismiss, icon = LgIcon.CLOSE)
        }
    }
}

@Composable
private fun PlayWithLabel(label: String, button: @Composable () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Lg.space.xs)) {
        button()
        Text(label, style = Lg.type.label, color = LocalContentColor.current)
    }
}

private fun genderName(code: String): String = when (code) {
    "m" -> "Masculine"
    "f" -> "Feminine"
    "n" -> "Neuter"
    else -> "Plural"
}

private const val SLOW_RATE = 0.7f
