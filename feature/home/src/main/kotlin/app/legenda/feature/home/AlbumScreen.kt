package app.legenda.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.data.AppGraph
import app.legenda.core.design.Lg
import app.legenda.core.design.MatchboxLabel
import app.legenda.core.design.Poster
import app.legenda.core.design.PressButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.Screen
import app.legenda.core.design.Tone
import app.legenda.feature.home.logic.Format

private const val LABELS_PER_ROW = 3

/** The matchbox album: stage bands as on the route, labels glued in at a slight tilt. */
@Composable
fun AlbumScreen(onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val model: AlbumViewModel = viewModel { AlbumViewModel(AppGraph.get(context)) }
    val state by model.stages.collectAsStateWithLifecycle()
    var open by rememberSaveable { mutableStateOf<String?>(null) }

    Screen(title = "Album", onBack = onBack) { padding ->
        when (val loaded = state) {
            Load.Loading -> LoadingPlaceholder(modifier = Modifier.padding(padding).padding(Lg.space.gutter))
            is Load.Failed -> FailedNote(
                message = loaded.message,
                onRetry = model::retry,
                modifier = Modifier.padding(padding),
            )
            is Load.Ready -> {
                val selected = loaded.value.flatMap { it.units }.firstOrNull { it.unit.id == open }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().padding(padding),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(Lg.space.md),
                ) {
                    loaded.value.forEach { albumStage ->
                        item(key = "stage-${albumStage.stage.number}") {
                            AlbumBand(albumStage)
                        }
                        val rows = albumStage.units.chunked(LABELS_PER_ROW)
                        items(rows, key = { row -> row.first().unit.id }) { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Lg.space.gutter),
                                horizontalArrangement = Arrangement.spacedBy(Lg.space.sm),
                            ) {
                                row.forEach { albumUnit ->
                                    LabelCell(albumUnit, modifier = Modifier.weight(1f)) { open = albumUnit.unit.id }
                                }
                                repeat(LABELS_PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
                selected?.let { unit ->
                    Dialog(onDismissRequest = { open = null }) {
                        LabelDetail(unit = unit, onDismiss = { open = null })
                    }
                }
            }
        }
    }
}

/** A stage band with the earned count as a poster numeral. */
@Composable
private fun AlbumBand(albumStage: AlbumStage) {
    val content = LocalContentColor.current
    val earned = albumStage.units.count { it.earned }
    Poster(
        ink = stageInk(albumStage.stage.number),
        modifier = Modifier.fillMaxWidth(),
        pattern = stagePattern(albumStage.stage.number),
        rayCentre = Offset(0.85f, 0.2f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Lg.space.gutter, vertical = Lg.space.lg),
            verticalArrangement = Arrangement.spacedBy(Lg.space.xs),
        ) {
            Text(albumStage.stage.title, style = Lg.type.poster)
            RussianText(albumStage.stage.titleRu, style = Lg.type.heading, color = content)
            Row {
                Text("$earned", style = Lg.type.poster, modifier = Modifier.alignByBaseline())
                Spacer(Modifier.width(Lg.space.sm))
                Text("of ${albumStage.units.size} earned", style = Lg.type.label, modifier = Modifier.alignByBaseline())
            }
        }
    }
}

@Composable
private fun LabelCell(albumUnit: AlbumUnit, modifier: Modifier, onOpen: () -> Unit) {
    val colors = Lg.colors
    val tilt = if (albumUnit.earned) Format.tiltDegrees(albumUnit.unit.id) else 0f
    Column(
        modifier = modifier.clickable(role = Role.Button, onClick = onOpen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Lg.space.xs),
    ) {
        MatchboxLabel(
            unitId = albumUnit.unit.id,
            title = albumUnit.unit.titleRu,
            locked = !albumUnit.earned,
            modifier = Modifier.fillMaxWidth().graphicsLayer { rotationZ = tilt },
        )
        Text(
            albumUnit.unit.title,
            style = Lg.type.small,
            color = colors.ink,
            maxLines = 2,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Text(
            if (albumUnit.earned) "Earned" else "Locked",
            style = Lg.type.small,
            color = if (albumUnit.earned) colors.good else colors.inkMuted,
        )
    }
}

/** An enlarged label on a poster ground of its stage colour, with its goal and what earns it. */
@Composable
fun LabelDetail(unit: AlbumUnit, onDismiss: () -> Unit) {
    Poster(
        ink = stageInk(unit.unit.stage),
        modifier = Modifier.fillMaxWidth().padding(Lg.space.gutter),
        pattern = stagePattern(unit.unit.stage),
        rayCentre = Offset(0.5f, 0.3f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Lg.space.lg),
            verticalArrangement = Arrangement.spacedBy(Lg.space.md),
        ) {
            MatchboxLabel(
                unitId = unit.unit.id,
                title = unit.unit.titleRu,
                locked = !unit.earned,
                modifier = Modifier.align(Alignment.CenterHorizontally).fillMaxWidth(LABEL_SHARE),
            )
            Text(unit.unit.title, style = Lg.type.title)
            Text(unit.unit.goal, style = Lg.type.body)
            Text(
                if (unit.earned) "Earned. The six steps of this unit are done." else unit.lockedReason.orEmpty(),
                style = Lg.type.body,
            )
            PressButton(text = "Close", onClick = onDismiss, tone = Tone.PLAIN)
        }
    }
}

private const val LABEL_SHARE = 0.6f
