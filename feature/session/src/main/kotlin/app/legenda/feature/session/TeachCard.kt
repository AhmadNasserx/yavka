package app.legenda.feature.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.legenda.core.design.CursiveText
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PronunciationText
import app.legenda.core.design.QuietButton
import app.legenda.core.design.SpeakerButton
import app.legenda.core.engine.model.Word
import app.legenda.core.engine.session.Exercise

/**
 * A new word as a poster: the Russian word large and centred, its cursive form beneath, on a field whose colour and print change with the word's position, so neighbours differ. The play row straddles the poster's
 * lower edge. The meaning and the rest sit on paper below.
 */
@Composable
internal fun TeachCard(item: Exercise.Teach, onPlay: (String, Boolean) -> Unit) {
    val word = item.word
    val colors = Lg.colors
    val posters = listOf(
        colors.primary to PosterPattern.RAYS,
        colors.red to PosterPattern.STRIPES,
        colors.mustard to PosterPattern.DOTS,
    )
    val (ink, pattern) = posters[wordPosition(word) % posters.size]
    val phrase = word.ru.contains(' ')
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val posterHeight = maxHeight * POSTER_SHARE
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            // The poster is at least half the height, and grows when a long phrase or a large font needs more room.
            Poster(
                ink = ink,
                pattern = pattern,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(min = posterHeight).padding(horizontal = Lg.space.gutter),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val on = LocalContentColor.current
                    FitText(
                        text = showRu(word.ru),
                        style = Lg.type.russianHero,
                        color = on,
                        maxSp = WORD_SP,
                        minSp = WORD_MIN_SP,
                        maxLines = if (phrase) 2 else 1,
                    )
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CursiveText(text = word.ru, color = on)
                    }
                    PronunciationText(
                        ru = word.ru,
                        modifier = Modifier.fillMaxWidth(),
                        style = Lg.type.bodyStrong,
                        color = on,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            if (!LocalVoiceMissing.current) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = -PLAY_OVERLAP)
                        .padding(horizontal = Lg.space.gutter),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .background(colors.surface, RoundedCornerShape(SHEET_RADIUS))
                            .padding(horizontal = Lg.space.md, vertical = Lg.space.xs),
                        horizontalArrangement = Arrangement.spacedBy(Lg.space.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SpeakerButton(onClick = { onPlay(word.ru, false) }, large = true, contentDescription = "Play")
                        QuietButton(text = "Slow", onClick = { onPlay(word.ru, true) }, icon = LgIcon.SLOW)
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.sm, bottom = Lg.space.lg),
                verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
            ) {
                Text(word.en, style = Lg.type.title, color = colors.ink)
                word.hint?.let { Text(it, style = Lg.type.body, color = colors.inkMuted) }
                word.pair?.let { partner ->
                    Text("Partner verb: ${showRu(partner)}", style = Lg.type.bodyStrong, color = colors.ink)
                }
                item.example?.let { example ->
                    Column(verticalArrangement = Arrangement.spacedBy(Lg.space.xs)) {
                        Text(example.ru, style = Lg.type.russian, color = colors.ink)
                        PronunciationText(ru = example.ru)
                        Text(example.en, style = Lg.type.body, color = colors.inkMuted)
                    }
                }
            }
        }
    }
}

private fun wordPosition(word: Word): Int = word.id.takeLast(2).toIntOrNull() ?: 0


private const val WORD_SP = 56
private const val WORD_MIN_SP = 28
private const val POSTER_SHARE = 0.5f
private val PLAY_OVERLAP = 26.dp
private val SHEET_RADIUS = 6.dp
