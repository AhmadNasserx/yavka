package app.legenda.feature.session

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.legenda.core.design.Lg
import app.legenda.core.design.RussianText
import app.legenda.core.design.SpeakerButton
import app.legenda.core.design.Voron
import app.legenda.core.design.VoronMood
import app.legenda.core.design.onPoster
import app.legenda.core.engine.model.Block

/** One block of a briefing. Unknown kinds fall back to their text, so new content never disappears. */
@Composable
internal fun BriefingBlockView(block: Block, ink: Color, onPlay: (String, Boolean) -> Unit) {
    when (block.kind) {
        "example" -> ExampleBlock(ru = block.ru.orEmpty(), en = block.en.orEmpty(), ink = ink, onPlay = onPlay)
        "table" -> TableBlock(rows = block.rows.orEmpty(), ink = ink)
        "tip" -> TipBlock(text = block.text.orEmpty())
        else -> block.text?.let { Text(it, style = Lg.type.body, color = Lg.colors.ink) }
    }
}

/** An example on paper with a rule of the stage colour down its left edge. */
@Composable
private fun ExampleBlock(ru: String, en: String, ink: Color, onPlay: (String, Boolean) -> Unit) {
    val colors = Lg.colors
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(Modifier.width(RULE_WIDTH).fillMaxHeight().background(ink))
        Row(
            modifier = Modifier.weight(1f).padding(start = Lg.space.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Lg.space.xs)) {
                RussianText(ru, style = Lg.type.russian, color = colors.ink)
                Text(en, style = Lg.type.body, color = colors.inkMuted)
            }
            SpeakerButton(onClick = { onPlay(ru, false) }, contentDescription = "Play example")
        }
    }
}

/**
 * A table that fills the width, with its columns shrinking and wrapping to fit. It scrolls sideways only when
 * its longest words are wider than the screen. The header row is filled with the stage colour at full strength;
 * its text uses the colour readable on that fill.
 */
@Composable
private fun TableBlock(rows: List<List<String>>, ink: Color) {
    val colors = Lg.colors
    val columns = rows.maxOfOrNull { it.size } ?: 0
    val headerText = onPoster(ink)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val minWidthPx = with(LocalDensity.current) { maxWidth.roundToPx() }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .border(1.dp, colors.line, Lg.shape.medium),
        ) {
            TableLayout(columns = columns, minWidthPx = minWidthPx) {
                rows.forEachIndexed { rowIndex, row ->
                    for (columnIndex in 0 until columns) {
                        val header = rowIndex == 0
                        val rowLabel = columnIndex == 0
                        Box(
                            modifier = Modifier
                                .background(
                                    when {
                                        header -> ink
                                        rowLabel -> colors.surface
                                        else -> colors.raised
                                    },
                                )
                                .border(0.5.dp, colors.line)
                                .padding(horizontal = Lg.space.sm, vertical = Lg.space.sm),
                        ) {
                            Text(
                                text = showRu(row.getOrNull(columnIndex).orEmpty()),
                                style = if (header || rowLabel) Lg.type.bodyStrong else Lg.type.body,
                                color = if (header) headerText else colors.ink,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A tip from Voron, the raven: a small figure beside a surface panel. */
@Composable
private fun TipBlock(text: String) {
    val colors = Lg.colors
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        Voron(mood = VoronMood.IDLE, modifier = Modifier.size(64.dp))
        Spacer(Modifier.size(Lg.space.md))
        Column(
            modifier = Modifier
                .weight(1f)
                .background(colors.surface, Lg.shape.medium)
                .padding(Lg.space.md),
            verticalArrangement = Arrangement.spacedBy(Lg.space.xs),
        ) {
            Text("Field tip", style = Lg.type.label, color = colors.inkMuted)
            Text(text, style = Lg.type.body, color = colors.ink)
        }
    }
}

private val RULE_WIDTH = 4.dp
