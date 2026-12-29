package app.legenda.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.legenda.core.data.CardInfo
import app.legenda.core.design.Lg
import app.legenda.core.design.PronunciationText
import app.legenda.core.design.RussianText
import app.legenda.core.design.SpeakerButton
import app.legenda.core.engine.model.Survival
import app.legenda.feature.home.logic.ArchiveFilter
import app.legenda.feature.home.logic.ArchiveRules

private val ROW_MIN_HEIGHT = 64.dp

/** Learned words as one paper block: a hairline between rows, no card per word. */
fun LazyListScope.wordItems(
    words: Load<List<CardInfo>>,
    query: String,
    filter: ArchiveFilter,
    nowMillis: Long,
    onOpen: (String) -> Unit,
) {
    when (words) {
        Load.Loading -> item(key = "words-loading") { LoadingPlaceholder(modifier = Modifier.padding(Lg.space.gutter)) }
        is Load.Failed -> item(key = "words-failed") { FailedNote(words.message, modifier = Modifier.padding(Lg.space.gutter)) }
        is Load.Ready -> {
            val all = words.value
            if (all.isEmpty()) {
                item(key = "words-empty") {
                    Text(
                        "No words yet. Your first lesson adds them.",
                        style = Lg.type.body,
                        color = Lg.colors.ink,
                        modifier = Modifier.padding(Lg.space.gutter),
                    )
                }
                return
            }
            val shown = all
                .filter { ArchiveRules.matchesQuery(query, it.word) && ArchiveRules.matches(filter, it.state, nowMillis) }
                .sortedBy { it.state.due }
            item(key = "words-count") {
                Text(
                    "${shown.size} of ${all.size} words",
                    style = Lg.type.small,
                    color = Lg.colors.inkMuted,
                    modifier = Modifier.padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.md, bottom = Lg.space.xs),
                )
            }
            if (shown.isEmpty()) {
                item(key = "words-none") {
                    Text(
                        "No word matches. Try another search or filter.",
                        style = Lg.type.body,
                        color = Lg.colors.ink,
                        modifier = Modifier.padding(Lg.space.gutter),
                    )
                }
            }
            itemsIndexed(shown, key = { _, card -> card.word.id }) { index, card ->
                Column {
                    WordRow(card = card, onOpen = { onOpen(card.word.id) })
                    if (index < shown.lastIndex) {
                        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter).height(1.dp).background(Lg.colors.line))
                    }
                }
            }
        }
    }
}

@Composable
private fun WordRow(card: CardInfo, onOpen: () -> Unit) {
    val colors = Lg.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .defaultMinSize(minHeight = ROW_MIN_HEIGHT)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = Lg.space.gutter, vertical = Lg.space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            RussianText(card.word.ru, style = Lg.type.russian, color = colors.ink)
            PronunciationText(ru = card.word.ru)
            Text(card.word.en, style = Lg.type.small, color = colors.inkMuted)
        }
        Spacer(Modifier.width(Lg.space.sm))
        StrengthBars(level = ArchiveRules.strength(card.state))
    }
}

/** Four small steps, filled to the level. Described in words for assistive tech. */
@Composable
fun StrengthBars(level: Int, modifier: Modifier = Modifier) {
    val colors = Lg.colors
    val name = ArchiveRules.strengthName(level)
    val steps = ArchiveRules.STRENGTH_STEPS
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "Strength: $name, $level of $steps"
        },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(steps) { index ->
            Box(
                modifier = Modifier
                    .size(width = 12.dp, height = 8.dp)
                    .background(if (index < level) colors.primary else colors.line, Lg.shape.small),
            )
        }
    }
}

/** Four steps with the level in words, used where there is room to read it. */
@Composable
fun StrengthMark(level: Int) {
    val colors = Lg.colors
    val name = ArchiveRules.strengthName(level)
    Row(verticalAlignment = Alignment.CenterVertically) {
        StrengthBars(level = level)
        Spacer(Modifier.width(Lg.space.sm))
        Text(name.replaceFirstChar { it.uppercase() }, style = Lg.type.small, color = colors.inkMuted)
    }
}

fun LazyListScope.briefingItems(briefings: Load<List<BriefingItem>>, onOpen: (String) -> Unit) {
    when (briefings) {
        Load.Loading -> item(key = "briefings-loading") { LoadingPlaceholder(modifier = Modifier.padding(Lg.space.gutter)) }
        is Load.Failed -> item(key = "briefings-failed") { FailedNote(briefings.message, modifier = Modifier.padding(Lg.space.gutter)) }
        is Load.Ready -> {
            if (briefings.value.isEmpty()) {
                item(key = "briefings-empty") {
                    Text(
                        "No briefing is open yet. The first unit opens the first one.",
                        style = Lg.type.body,
                        color = Lg.colors.ink,
                        modifier = Modifier.padding(Lg.space.gutter),
                    )
                }
            }
            items(briefings.value, key = { it.unitId }) { briefing ->
                HomePanel(
                    modifier = Modifier.padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.sm),
                    onClick = { onOpen(briefing.unitId) },
                ) {
                    Text("Stage ${briefing.stage}, ${briefing.unitTitle}", style = Lg.type.small, color = Lg.colors.inkMuted)
                    Text(briefing.briefingTitle, style = Lg.type.heading, color = Lg.colors.ink)
                }
            }
        }
    }
}

fun LazyListScope.lifelineItems(phrases: Load<List<Survival>>, onSpeak: (String) -> Unit) {
    when (phrases) {
        Load.Loading -> item(key = "lifelines-loading") { LoadingPlaceholder(modifier = Modifier.padding(Lg.space.gutter)) }
        is Load.Failed -> item(key = "lifelines-failed") { FailedNote(phrases.message, modifier = Modifier.padding(Lg.space.gutter)) }
        is Load.Ready -> items(phrases.value, key = { it.ru }) { phrase ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpeakerButton(
                    onClick = { onSpeak(phrase.ru) },
                    contentDescription = "Play: ${phrase.en}",
                )
                Spacer(Modifier.width(Lg.space.md))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Lg.space.xs)) {
                    RussianText(phrase.ru, style = Lg.type.russian, color = Lg.colors.ink)
                    PronunciationText(ru = phrase.ru)
                    Text(phrase.en, style = Lg.type.body, color = Lg.colors.ink)
                    Text(phrase.whenToUse, style = Lg.type.small, color = Lg.colors.inkMuted)
                }
            }
        }
    }
}
