package app.legenda.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.audio.Audio
import app.legenda.core.data.AppGraph
import app.legenda.core.design.Lg
import app.legenda.core.engine.nav.Navigate
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.SessionKind
import app.legenda.feature.home.logic.ArchiveFilter
import app.legenda.feature.home.logic.ArchiveRules
import kotlinx.coroutines.launch

private enum class Segment(val label: String) { WORDS("Words"), BRIEFINGS("Briefings"), LIFELINES("Lifelines") }

/**
 * The Archive: a mustard block when words are fading, three equal segments, quiet filters, the
 * learned words as one paper block of rows, briefings of open units and the lifelines.
 */
@Composable
fun ArchiveTab(navigate: Navigate, listState: LazyListState) {
    val context = LocalContext.current.applicationContext
    val model: ArchiveViewModel = viewModel { ArchiveViewModel(AppGraph.get(context)) }
    val words by model.words.collectAsStateWithLifecycle()
    val briefings by model.briefings.collectAsStateWithLifecycle()
    val phrases by model.survival.collectAsStateWithLifecycle()
    var segmentIndex by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var filterIndex by rememberSaveable { mutableIntStateOf(ArchiveFilter.ALL.ordinal) }
    var openWord by rememberSaveable { mutableStateOf<String?>(null) }
    val segment = Segment.entries[segmentIndex]
    val filter = ArchiveFilter.entries[filterIndex]
    val now = model.nowMillis()
    val audio = Audio.get(context)
    val scope = rememberCoroutineScope()
    val gutter = Lg.space.gutter
    val fading = (words as? Load.Ready)?.value?.count { ArchiveRules.matches(ArchiveFilter.FADING, it.state, now) } ?: 0

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item(key = "title") {
            Text(
                "Archive",
                style = Lg.type.title,
                color = Lg.colors.ink,
                modifier = Modifier
                    .padding(start = gutter, end = gutter, top = Lg.space.lg)
                    .semantics { heading() },
            )
        }
        if (fading > 0) {
            item(key = "fading") {
                FadingBlock(
                    count = fading,
                    onReview = { navigate(Route.Session(kind = SessionKind.REVIEW)) },
                    modifier = Modifier.padding(start = gutter, end = gutter, top = Lg.space.md),
                )
            }
        }
        item(key = "segments") {
            SegmentBar(
                labels = Segment.entries.map { it.label },
                selected = segmentIndex,
                onSelect = { segmentIndex = it },
                modifier = Modifier.padding(start = gutter, end = gutter, top = Lg.space.md),
            )
        }
        when (segment) {
            Segment.WORDS -> {
                item(key = "search") {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = gutter, end = gutter, top = Lg.space.md)
                            .semantics { contentDescription = "Search words" },
                        singleLine = true,
                        label = { Text("Search in Russian or English", style = Lg.type.small) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Lg.colors.primary,
                            unfocusedBorderColor = Lg.colors.line,
                            focusedTextColor = Lg.colors.ink,
                            unfocusedTextColor = Lg.colors.ink,
                            cursorColor = Lg.colors.primary,
                            focusedContainerColor = Lg.colors.raised,
                            unfocusedContainerColor = Lg.colors.raised,
                        ),
                    )
                }
                item(key = "filters") {
                    FilterLine(
                        labels = ArchiveFilter.entries.map { filterLabel(it) },
                        selected = filterIndex,
                        onSelect = { filterIndex = it },
                        modifier = Modifier.padding(start = gutter, end = gutter, top = Lg.space.xs),
                    )
                }
                wordItems(words, query, filter, now) { openWord = it }
            }
            Segment.BRIEFINGS -> briefingItems(briefings) { navigate(Route.Briefing(unitId = it)) }
            Segment.LIFELINES -> lifelineItems(phrases) { text -> scope.launch { audio.speak(text) } }
        }
    }

    val card = (words as? Load.Ready)?.value?.firstOrNull { it.word.id == openWord }
    if (card != null) {
        WordSheet(
            card = card,
            nowMillis = now,
            examples = { model.examples(card.word) },
            onSpeak = { text, rate -> scope.launch { audio.speak(text, rate = rate) } },
            onDismiss = { openWord = null },
        )
    }
}

private fun filterLabel(filter: ArchiveFilter): String = when (filter) {
    ArchiveFilter.ALL -> "All"
    ArchiveFilter.FADING -> "Fading"
    ArchiveFilter.SOLID -> "Solid"
    ArchiveFilter.DIFFICULT -> "Difficult"
}

/** Mustard block at the top of the archive, only while words are fading. */
@Composable
private fun FadingBlock(count: Int, onReview: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Lg.colors
    TintedPanel(tint = colors.mustardSoft, modifier = modifier) {
        Text(app.legenda.feature.home.logic.Format.fadingLine(count), style = Lg.type.heading, color = colors.ink)
        app.legenda.core.design.PressButton(text = "Review", onClick = onReview, tone = app.legenda.core.design.Tone.MUSTARD)
    }
}

/** Three equal segments across the width. The chosen one is a tinted block with a printed edge. */
@Composable
private fun SegmentBar(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = Lg.colors
    Row(modifier = modifier.fillMaxWidth().height(SEGMENT_HEIGHT)) {
        labels.forEachIndexed { index, label ->
            val chosen = index == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .background(if (chosen) colors.primarySoft else colors.surface)
                    .drawBehind {
                        if (chosen) {
                            val edge = 3.dp.toPx()
                            drawRect(color = colors.primary, topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - edge), size = Size(size.width, edge))
                        }
                    }
                    .selectable(selected = chosen, role = Role.Tab) { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = if (chosen) Lg.type.bodyStrong else Lg.type.label, color = colors.ink)
            }
        }
    }
}

/** Filters are small and quiet: text with an underline for the chosen one. */
@Composable
private fun FilterLine(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = Lg.colors
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Lg.space.lg)) {
        labels.forEachIndexed { index, label ->
            val chosen = index == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .selectable(selected = chosen, role = Role.RadioButton) { onSelect(index) },
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(label, style = Lg.type.small, color = if (chosen) colors.ink else colors.inkMuted)
                if (chosen) {
                    Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(colors.primary))
                }
            }
        }
    }
}

private val SEGMENT_HEIGHT = 48.dp
