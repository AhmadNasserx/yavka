package app.legenda.feature.home

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.legenda.core.data.AppGraph
import app.legenda.core.design.Lg
import app.legenda.core.design.MatchboxLabel
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PosterSheet
import app.legenda.core.design.QuietButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.Screen
import app.legenda.core.design.stageColor
import app.legenda.core.engine.model.Stage
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.model.UnitSummary
import kotlinx.coroutines.CancellationException

private const val ALBUM_COLUMNS = 3

/** The matchbox album: every unit's label by stage, earned ones in full print, the rest as pale proofs. */
@Composable
fun AlbumScreen(onBack: () -> Unit) {
    val graph = AppGraph.get(LocalContext.current.applicationContext as Application)
    var load by remember { mutableStateOf<Load<List<Stage>>>(Load.Loading) }
    var attempt by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf<UnitSummary?>(null) }
    val progress by graph.progress.state.collectAsState(initial = null)
    LaunchedEffect(attempt) {
        load = Load.Loading
        load = try {
            Load.Ready(graph.course.index().stages)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Load.Failed(readableError(error))
        }
    }
    val earned = progress?.stepsDone.orEmpty()
        .filterValues { steps -> steps.containsAll(UnitStep.entries) }
        .keys

    Screen(title = "Matchbox album", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            val stages = (load as? Load.Ready<List<Stage>>)?.value.orEmpty()
            AlbumPoster(earned = earned.size, total = stages.sumOf { it.units.size })
            PosterSheet(overlap = 20.dp, padding = PaddingValues(Lg.space.gutter)) {
                when (val state = load) {
                    Load.Loading -> LoadingPlaceholder()
                    is Load.Failed -> FailedNote(state.message, onRetry = { attempt++ })
                    is Load.Ready<List<Stage>> -> state.value.forEach { stage ->
                        StageLabels(stage, earned) { open = it }
                        Spacer(Modifier.height(Lg.space.xl))
                    }
                }
            }
        }
    }

    open?.let { unit ->
        val have = unit.id in earned
        AlertDialog(
            onDismissRequest = { open = null },
            containerColor = Lg.colors.surface,
            title = { Text(unit.title, style = Lg.type.heading, color = Lg.colors.ink) },
            text = {
                Column {
                    MatchboxLabel(
                        unitId = unit.id,
                        locked = !have,
                        title = unit.titleRu,
                        modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f),
                    )
                    Spacer(Modifier.height(Lg.space.sm))
                    Text(
                        if (have) "Earned by finishing stage ${unit.stage}, unit ${unit.order}." else "Finish all six steps of this unit to earn it.",
                        style = Lg.type.body,
                        color = Lg.colors.ink,
                    )
                }
            },
            confirmButton = { QuietButton(text = "Close", onClick = { open = null }) },
        )
    }
}

@Composable
private fun AlbumPoster(earned: Int, total: Int) {
    Poster(ink = Lg.colors.mustard, modifier = Modifier.fillMaxWidth(), pattern = PosterPattern.RAYS) {
        val on = LocalContentColor.current
        Column(modifier = Modifier.padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.lg, bottom = 44.dp)) {
            Text("$earned of $total", style = Lg.type.poster, color = on)
            Text("labels earned", style = Lg.type.heading, color = on)
        }
    }
}

@Composable
private fun StageLabels(stage: Stage, earned: Set<String>, onOpen: (UnitSummary) -> Unit) {
    val line = stageColor(stage.number, Lg.colors.isDark)
    Text(
        "Stage ${stage.number}: ${stage.title}",
        style = Lg.type.title,
        color = Lg.colors.ink,
        modifier = Modifier.semantics { heading() },
    )
    RussianText(text = stage.titleRu, style = Lg.type.label, color = Lg.colors.inkMuted)
    Spacer(Modifier.height(Lg.space.xs))
    Box(Modifier.fillMaxWidth().height(6.dp).background(line, Lg.shape.small))
    Spacer(Modifier.height(Lg.space.md))
    Column(verticalArrangement = Arrangement.spacedBy(Lg.space.md)) {
        stage.units.chunked(ALBUM_COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.md)) {
                row.forEach { unit ->
                    Column(modifier = Modifier.weight(1f).clickable { onOpen(unit) }) {
                        MatchboxLabel(
                            unitId = unit.id,
                            locked = unit.id !in earned,
                            title = unit.titleRu,
                            modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f),
                        )
                        Text(unit.title, style = Lg.type.small, color = Lg.colors.inkMuted, maxLines = 2)
                    }
                }
                repeat(ALBUM_COLUMNS - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}
