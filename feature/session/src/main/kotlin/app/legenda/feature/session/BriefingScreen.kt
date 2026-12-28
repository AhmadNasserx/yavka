package app.legenda.feature.session

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.legenda.core.audio.Audio
import app.legenda.core.audio.TtsStatus
import app.legenda.core.data.AppGraph
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.Panel
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PosterSheet
import app.legenda.core.design.PressButton
import app.legenda.core.design.QuietButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.Screen
import app.legenda.core.design.SpeakerButton
import app.legenda.core.design.VoronMood
import app.legenda.core.design.VoronSays
import app.legenda.core.design.stageColor
import app.legenda.core.engine.model.Block
import app.legenda.core.engine.model.CourseUnit
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.nav.Navigate
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.SessionKind
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** A unit's grammar briefing, read like a one page field note under a poster in the stage colour. */
@Composable
fun BriefingScreen(unitId: String, navigate: Navigate, onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext as Application
    val graph = AppGraph.get(context)
    val audio = Audio.get(context)
    val voice by audio.ttsStatus.collectAsState()
    val scope = rememberCoroutineScope()
    var unit by remember { mutableStateOf<CourseUnit?>(null) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(unitId, attempt) {
        failed = false
        try {
            unit = graph.course.unit(unitId)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            failed = true
        }
    }
    val say: (String) -> Unit = { text ->
        audio.stop()
        scope.launch { audio.speak(text, rate = 0.85f) }
    }

    Screen(
        title = "Briefing",
        onBack = onBack,
        bottomBar = {
            if (unit != null) {
                Column(Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.md)) {
                    PressButton(
                        text = "Start lesson 1",
                        onClick = { navigate(Route.Session(SessionKind.LESSON, unitId, UnitStep.LESSON_1)) },
                        icon = LgIcon.PLAY,
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            val loaded = unit
            when {
                failed -> Panel(modifier = Modifier.padding(horizontal = Lg.space.gutter)) {
                    Text("This briefing did not load.", style = Lg.type.body, color = Lg.colors.ink)
                    QuietButton(text = "Try again", onClick = { attempt++ })
                }
                loaded == null -> Unit
                else -> {
                    Poster(ink = stageColor(loaded.stage, Lg.colors.isDark), modifier = Modifier.fillMaxWidth(), pattern = PosterPattern.STRIPES) {
                        val on = LocalContentColor.current
                        Column(Modifier.padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.lg, bottom = 44.dp)) {
                            Text("Stage ${loaded.stage}, unit ${loaded.order}: ${loaded.title}", style = Lg.type.label, color = on)
                            Spacer(Modifier.height(Lg.space.xs))
                            Text(loaded.briefing.title, style = Lg.type.poster, color = on)
                        }
                    }
                    PosterSheet(overlap = 20.dp, padding = PaddingValues(Lg.space.gutter)) {
                        Column(verticalArrangement = Arrangement.spacedBy(Lg.space.lg)) {
                            loaded.briefing.blocks.forEach { block ->
                                BriefingBlock(block, canPlay = voice == TtsStatus.READY, onSay = say)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BriefingBlock(block: Block, canPlay: Boolean, onSay: (String) -> Unit) {
    val colors = Lg.colors
    when (block.kind) {
        "example" -> Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                RussianText(text = block.ru.orEmpty())
                Text(block.en.orEmpty(), style = Lg.type.small, color = colors.inkMuted)
            }
            if (canPlay && !block.ru.isNullOrBlank()) {
                SpeakerButton(onClick = { onSay(block.ru.orEmpty()) }, contentDescription = "Play ${block.en.orEmpty()}")
            }
        }
        "table" -> BriefingTable(block.rows.orEmpty())
        "tip" -> VoronSays(mood = VoronMood.TALKING, voronSize = 64.dp) {
            Text(block.text.orEmpty(), style = Lg.type.body, color = colors.ink)
        }
        else -> Text(block.text.orEmpty(), style = Lg.type.body, color = colors.ink)
    }
}

/** A real table: a header row on the primary soft fill, then rows split by hairlines. Russian cells use the Russian type. */
@Composable
private fun BriefingTable(rows: List<List<String>>) {
    val colors = Lg.colors
    Column(Modifier.fillMaxWidth().background(colors.raised, Lg.shape.small)) {
        rows.forEachIndexed { index, row ->
            val header = index == 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (header) colors.primarySoft else colors.raised)
                    .padding(horizontal = Lg.space.md, vertical = Lg.space.sm),
            ) {
                row.forEach { cell ->
                    val russian = cell.any { it in '\u0400'..'\u04FF' }
                    if (russian) {
                        RussianText(text = cell, style = Lg.type.bodyStrong, modifier = Modifier.weight(1f))
                    } else {
                        Text(
                            cell,
                            style = if (header) Lg.type.label else Lg.type.body,
                            color = if (header) colors.ink else colors.inkMuted,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            if (index < rows.lastIndex) {
                Spacer(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
            }
        }
    }
}
