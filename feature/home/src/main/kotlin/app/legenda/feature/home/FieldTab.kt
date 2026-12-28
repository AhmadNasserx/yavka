package app.legenda.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LgIconView
import app.legenda.core.design.Panel
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PressButton
import app.legenda.core.design.stageColor
import app.legenda.core.engine.nav.Navigate
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.SessionKind

private data class Game(val title: String, val line: String, val icon: LgIcon, val ink: @Composable () -> Color, val route: Route)

/** Field: the recommended practice on a poster, then each game as its own wide panel with its colour mark. */
@Composable
fun FieldTab(state: MainUi, navigate: Navigate) {
    val progress = state.progress
    val (title, reason, route) = when {
        progress == null -> Triple("Practice", "Loading your progress.", null)
        progress.dueCount > 0 -> Triple("Review", "${progress.dueCount} words are fading. Bring them back first.", Route.Session(SessionKind.REVIEW))
        progress.cipherDone.size < state.cipherGroups -> Triple("Cipher room", "Crack the next letter group before the lessons get harder.", Route.CipherHub)
        progress.learnedCount > 0 -> Triple("Listening post", "Hear the words you know with no text at all.", Route.Session(SessionKind.LISTENING))
        else -> Triple("Numbers station", "A quick game while there are no words to review.", Route.Station)
    }
    val games = listOf(
        Game("Numbers station", "Type the numbers read through static. Best ${progress?.stationBest ?: 0}.", LgIcon.RADIO, { stageColor(4, Lg.colors.isDark) }, Route.Station),
        Game("Kim's tray", "Remember the objects before the cloth comes down. Best ${progress?.trayBest ?: 0}.", LgIcon.TRAY, { Lg.colors.mustard }, Route.Tray),
        Game("Shadowing", "Speak along with the voice.", LgIcon.MIC, { Lg.colors.ink }, Route.Shadow()),
        Game("Fast drills", "Quick answers on the words you know.", LgIcon.CLOCK, { Lg.colors.red }, Route.Session(SessionKind.QUICK)),
        Game("Listening post", "Audio only review.", LgIcon.SPEAKER, { stageColor(5, Lg.colors.isDark) }, Route.Session(SessionKind.LISTENING)),
        Game("Legend", "Rehearse the monologues of your cover.", LgIcon.MASK, { Lg.colors.ink }, Route.Legend),
        Game("Cipher room", "The alphabet, group by group.", LgIcon.CIPHER, { Lg.colors.red }, Route.CipherHub),
    )
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Poster(ink = Lg.colors.ink, modifier = Modifier.fillMaxWidth(), pattern = PosterPattern.RAYS) {
            val on = LocalContentColor.current
            Column(
                Modifier
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = Lg.space.gutter, vertical = Lg.space.lg),
            ) {
                Text("Next in the field", style = Lg.type.label, color = on)
                Text(title, style = Lg.type.poster, color = on)
                Text(reason, style = Lg.type.bodyStrong, color = on)
                if (route != null) {
                    Spacer(Modifier.height(Lg.space.md))
                    PressButton(text = "Go", onClick = { navigate(route) }, icon = LgIcon.PLAY)
                }
            }
        }
        Column(Modifier.padding(Lg.space.gutter), verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
            games.forEach { game ->
                val ink = game.ink()
                Panel(onClick = { navigate(game.route) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Panel(padding = androidx.compose.foundation.layout.PaddingValues(Lg.space.sm)) {
                            LgIconView(icon = game.icon, contentDescription = null, tint = ink, modifier = Modifier.size(32.dp))
                        }
                        Spacer(Modifier.width(Lg.space.md))
                        Column(Modifier.weight(1f)) {
                            Text(game.title, style = Lg.type.heading, color = Lg.colors.ink)
                            Text(game.line, style = Lg.type.small, color = Lg.colors.inkMuted)
                        }
                    }
                }
            }
        }
    }
}
