package app.legenda.feature.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.legenda.core.design.Lg
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PosterSheet
import app.legenda.core.design.PressButton
import app.legenda.core.design.VoronMedallion
import app.legenda.core.design.VoronMood
import app.legenda.core.design.VoronSays
import androidx.compose.foundation.layout.height

/** Group intro as a black poster with gold rays: the group's name, its letters and Voron, then the strategy on paper and Start pinned below. */
@Composable
fun CipherIntro(ui: CipherUi, onStart: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Poster(ink = Lg.colors.primary, pattern = PosterPattern.RAYS) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.xl),
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Lg.space.md),
                ) {
                    VoronMedallion(mood = VoronMood.IDLE, size = 200.dp)
                    Text(ui.title, style = Lg.type.poster.copy(fontSize = 40.sp, lineHeight = 42.sp))
                    Text(ui.letters.joinToString("  "), style = Lg.type.heading)
                }
            }
            PosterSheet(padding = androidx.compose.foundation.layout.PaddingValues(horizontal = Lg.space.gutter, vertical = Lg.space.lg)) {
                VoronSays(mood = VoronMood.IDLE, voronSize = 64.dp) {
                    Text(ui.strategy, style = Lg.type.body, color = Lg.colors.ink)
                }
                Spacer(Modifier.height(Lg.space.md))
                Text(
                    "Each letter with its sound and an example, a few quick tests, then up to eight words to read. About five minutes.",
                    style = Lg.type.small,
                    color = Lg.colors.inkMuted,
                )
                Spacer(Modifier.height(Lg.space.md))
                VoiceNotice(ui.ttsStatus)
            }
        }
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.md)) {
            PressButton(text = "Start", onClick = onStart)
        }
    }
}
