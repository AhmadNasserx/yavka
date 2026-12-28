package app.legenda.feature.home

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.legenda.core.audio.Audio
import app.legenda.core.data.CardInfo
import app.legenda.core.design.ChoiceState
import app.legenda.core.design.Lg
import app.legenda.core.design.Panel
import app.legenda.core.design.RussianText
import app.legenda.core.design.SpeakerButton
import app.legenda.core.design.Tile
import app.legenda.core.engine.nav.Navigate
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.text.Ru
import app.legenda.feature.home.logic.RouteLogic
import app.legenda.feature.home.logic.Strength
import kotlinx.coroutines.launch

private val SEGMENTS = listOf("Words", "Briefings", "Lifelines")
private val FILTERS = listOf("All", "Fading", "Solid", "Difficult")

/** Archive on plain paper: learned words with a strength mark, briefings of open units, survival phrases. */
@Composable
fun ArchiveTab(state: MainUi, navigate: Navigate) {
    var segment by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        Text(
            "Archive",
            style = Lg.type.title,
            color = Lg.colors.ink,
            modifier = Modifier.padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.lg),
        )
        Row(Modifier.padding(Lg.space.gutter), horizontalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
            SEGMENTS.forEachIndexed { i, label ->
                Tile(
                    text = label,
                    onClick = { segment = i },
                    modifier = Modifier.weight(1f),
                    state = if (i == segment) ChoiceState.SELECTED else ChoiceState.IDLE,
                )
            }
        }
        when (segment) {
            0 -> WordsList(state)
            1 -> BriefingsList(state, navigate)
            else -> LifelinesList(state)
        }
    }
}

@Composable
private fun WordsList(state: MainUi) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val clean = Ru.strip(query).trim().lowercase()
    val words = state.learned
        .filter { card ->
            clean.isEmpty() || Ru.strip(card.word.ru).lowercase().contains(clean) || card.word.en.lowercase().contains(clean)
        }
        .filter { card ->
            when (filter) {
                1 -> RouteLogic.strength(card.state, state.now) == Strength.FADING
                2 -> RouteLogic.strength(card.state, state.now) == Strength.SOLID
                3 -> card.state.lapses >= DIFFICULT_LAPSES
                else -> true
            }
        }
        .sortedBy { Ru.strip(it.word.ru) }
    Column(Modifier.padding(horizontal = Lg.space.gutter)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search words", style = Lg.type.label) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Lg.colors.primary,
                unfocusedBorderColor = Lg.colors.line,
                focusedTextColor = Lg.colors.ink,
                unfocusedTextColor = Lg.colors.ink,
            ),
        )
        Row(Modifier.padding(vertical = Lg.space.sm), horizontalArrangement = Arrangement.spacedBy(Lg.space.xs)) {
            FILTERS.forEachIndexed { i, label ->
                Tile(text = label, onClick = { filter = i }, modifier = Modifier.weight(1f), state = if (i == filter) ChoiceState.SELECTED else ChoiceState.IDLE)
            }
        }
    }
    if (words.isEmpty()) {
        Text(
            if (state.learned.isEmpty()) "Words you learn in lessons are kept here." else "No words match.",
            style = Lg.type.body,
            color = Lg.colors.inkMuted,
            modifier = Modifier.padding(Lg.space.gutter),
        )
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(words, key = { it.word.id }) { card -> WordRow(card, state.now) }
    }
}

private const val DIFFICULT_LAPSES = 3

/** A dense row: word, meaning, and a four step strength mark that is also said in words. */
@Composable
private fun WordRow(card: CardInfo, now: Long) {
    val audio = Audio.get(LocalContext.current.applicationContext as Application)
    val scope = rememberCoroutineScope()
    val strength = RouteLogic.strength(card.state, now)
    val filled = strength.ordinal + 1
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = Lg.space.gutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            RussianText(text = card.word.ru)
            Text(card.word.en, style = Lg.type.small, color = Lg.colors.inkMuted)
        }
        Row(
            Modifier.semantics { contentDescription = strength.name.lowercase() },
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            repeat(Strength.entries.size) { i ->
                Box(
                    Modifier
                        .size(width = 6.dp, height = 18.dp)
                        .background(if (i < filled) markColor(strength) else Lg.colors.line, Lg.shape.small),
                )
            }
        }
        Spacer(Modifier.width(Lg.space.md))
        SpeakerButton(onClick = { scope.launch { audio.speak(card.word.ru) } }, contentDescription = "Play ${card.word.en}")
    }
}

@Composable
private fun markColor(strength: Strength) = when (strength) {
    Strength.FADING -> Lg.colors.mustard
    Strength.SOLID -> Lg.colors.good
    else -> Lg.colors.ink
}

@Composable
private fun BriefingsList(state: MainUi, navigate: Navigate) {
    val index = (state.index as? Load.Ready<app.legenda.core.engine.model.CourseIndex>)?.value
    val stepsDone = state.progress?.stepsDone.orEmpty()
    val open = index?.stages?.flatMap { it.units }?.filter { it.id in stepsDone || it.id == state.progress?.currentUnitId }.orEmpty()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Lg.space.gutter)) {
        items(open, key = { it.id }) { unit ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable { navigate(Route.Briefing(unit.id)) }
                    .heightIn(min = 64.dp)
                    .padding(vertical = Lg.space.sm),
            ) {
                Text(unit.title, style = Lg.type.bodyStrong, color = Lg.colors.ink)
                Text("Stage ${unit.stage}, unit ${unit.order}", style = Lg.type.small, color = Lg.colors.inkMuted)
            }
        }
    }
}

@Composable
private fun LifelinesList(state: MainUi) {
    val audio = Audio.get(LocalContext.current.applicationContext as Application)
    val scope = rememberCoroutineScope()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Lg.space.gutter)) {
        items(state.survival) { phrase ->
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = Lg.space.xs), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    RussianText(text = phrase.ru)
                    Text("${phrase.en}. ${phrase.whenToUse}", style = Lg.type.small, color = Lg.colors.inkMuted)
                }
                SpeakerButton(onClick = { scope.launch { audio.speak(phrase.ru) } }, contentDescription = "Play ${phrase.en}")
            }
        }
    }
}
