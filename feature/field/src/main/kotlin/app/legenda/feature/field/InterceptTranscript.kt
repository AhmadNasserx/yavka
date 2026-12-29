package app.legenda.feature.field

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.legenda.core.design.Lg
import app.legenda.core.design.LocalReduceMotion
import app.legenda.core.design.PronunciationText
import app.legenda.core.design.RussianText
import app.legenda.core.design.SpeakerButton
import app.legenda.core.design.stageColor
import app.legenda.core.engine.model.Line
import kotlinx.coroutines.delay

private const val REVEAL_STEP_MS = 220L
private const val INTERCEPT_STAGE = 4
private val SpeakerIndent = 28.dp

/**
 * The transcript as a typed sheet, one line at a time. Each speaker is named in the stage ink and indented
 * by their place in the exchange; tapping the speaker plays that line.
 */
@Composable
internal fun Transcript(
    lines: List<Line>,
    translations: Boolean,
    playingLine: Int?,
    canPlay: Boolean,
    onPlay: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    var shown by remember(lines) { mutableIntStateOf(if (reduceMotion) lines.size else 0) }
    LaunchedEffect(lines) {
        while (shown < lines.size) {
            delay(REVEAL_STEP_MS)
            shown++
        }
    }
    val speakers = lines.map { it.speaker }.distinct()
    Column(modifier = modifier.fillMaxWidth()) {
        lines.forEachIndexed { index, line ->
            if (index < shown) {
                TranscriptRow(
                    index = index,
                    line = line,
                    place = speakers.indexOf(line.speaker),
                    translations = translations,
                    playing = playingLine == index,
                    canPlay = canPlay,
                    onPlay = onPlay,
                )
            }
        }
    }
}

@Composable
private fun TranscriptRow(
    index: Int,
    line: Line,
    place: Int,
    translations: Boolean,
    playing: Boolean,
    canPlay: Boolean,
    onPlay: (Int) -> Unit,
) {
    val colors = Lg.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = Lg.space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(start = SpeakerIndent * place.coerceAtLeast(0))) {
            Text(line.speaker, style = Lg.type.bodyStrong, color = stageColor(INTERCEPT_STAGE, colors.isDark))
            RussianText(line.ru, style = Lg.type.russian, color = colors.ink)
            PronunciationText(ru = line.ru)
            if (translations) Text(line.en, style = Lg.type.body, color = colors.inkMuted)
        }
        if (canPlay) {
            Spacer(Modifier.width(Lg.space.sm))
            SpeakerButton(
                onClick = { onPlay(index) },
                playing = playing,
                contentDescription = "Play line ${index + 1}",
            )
        }
    }
}
