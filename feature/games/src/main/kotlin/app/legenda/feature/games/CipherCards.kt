package app.legenda.feature.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.legenda.core.design.Lg
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PosterSheet
import app.legenda.core.design.PressButton
import app.legenda.core.design.PronunciationText
import app.legenda.core.design.RussianText
import app.legenda.core.design.SpeakerButton
import app.legenda.core.engine.model.Letter
import androidx.compose.foundation.layout.width

/**
 * One letter: the capitals at poster size with the cursive form beside them, then sound, hint and
 * example words on paper. Next is pinned at the bottom.
 */
@Composable
fun LetterCardView(letter: Letter, onPlay: (String) -> Unit, onNext: () -> Unit) {
    val colors = Lg.colors
    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Poster(ink = colors.primary, pattern = PosterPattern.RAYS) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(LETTER_POSTER_HEIGHT),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(letter.upper, style = Lg.type.poster.copy(fontSize = 112.sp, lineHeight = 116.sp))
                    Text(letter.lower, style = Lg.type.poster.copy(fontSize = 112.sp, lineHeight = 116.sp))
                    Spacer(Modifier.width(Lg.space.md))
                    Text(
                        "${letter.upper}${letter.lower}",
                        style = Lg.type.cursive.copy(fontSize = 60.sp, lineHeight = 68.sp),
                    )
                }
            }
            PosterSheet(padding = androidx.compose.foundation.layout.PaddingValues(horizontal = Lg.space.gutter, vertical = Lg.space.lg)) {
                Text("Sound", style = Lg.type.label, color = colors.inkMuted)
                Text(letter.sound, style = Lg.type.bodyStrong, color = colors.ink)
                Spacer(Modifier.height(Lg.space.sm))
                Text(letter.hint, style = Lg.type.body, color = colors.ink)
                Spacer(Modifier.height(Lg.space.md))
                Text("Example words", style = Lg.type.label, color = colors.inkMuted)
                letter.words.forEach { word ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = Lg.space.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            RussianText(word.ru, color = colors.ink)
                            PronunciationText(ru = word.ru)
                            Text(word.en, style = Lg.type.small, color = colors.inkMuted)
                        }
                        SpeakerButton(onClick = { onPlay(word.ru) }, contentDescription = "Play ${word.en}")
                    }
                }
                if (letter.confusable.isNotEmpty()) {
                    Spacer(Modifier.height(Lg.space.sm))
                    Text(
                        "Easy to mix up with ${letter.confusable.joinToString(", ")}.",
                        style = Lg.type.small,
                        color = colors.inkMuted,
                    )
                }
            }
        }
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.md)) {
            PressButton(text = "Next", onClick = onNext)
        }
    }
}

private val LETTER_POSTER_HEIGHT = 200.dp
