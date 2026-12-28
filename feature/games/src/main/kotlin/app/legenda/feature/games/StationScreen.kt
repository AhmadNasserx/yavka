package app.legenda.feature.games

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.audio.TtsStatus
import app.legenda.core.design.LabelValue
import app.legenda.core.design.Lg
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PressButton
import app.legenda.core.design.Screen
import app.legenda.core.design.VoronMood
import app.legenda.feature.games.station.StationNumbers

/** The numbers station. Leaving at any point ends the game and records it when a round was answered. */
@Composable
fun StationScreen(onExit: () -> Unit) {
    val application = LocalContext.current.applicationContext as Application
    val viewModel: StationViewModel = viewModel(factory = StationViewModel.factory(application))
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.pause() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.resume() }

    Screen(title = "Numbers station", onBack = onExit) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (ui.phase) {
                StationPhase.START -> StationStart(ui, onTune = viewModel::start)
                StationPhase.PLAYING, StationPhase.REVEALED -> StationPlay(
                    ui = ui,
                    onDigit = viewModel::digit,
                    onDelete = viewModel::backspace,
                    onSend = viewModel::send,
                    onReplay = viewModel::replay,
                    onContinue = viewModel::advance,
                )
                StationPhase.SAVING -> Frame { CalmPanel("Saving the game.") }
                StationPhase.SAVE_FAILED -> Frame { CalmPanel(ui.error.orEmpty(), "Try again", viewModel::retry) }
                StationPhase.RESULT -> StationResultPanel(ui, onAgain = viewModel::start, onDone = onExit)
            }
        }
    }
}

@Composable
private fun Frame(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.md),
        verticalArrangement = Arrangement.spacedBy(Lg.space.md),
    ) {
        content()
    }
}

/** Start: a blue poster with the radio, the best score as a numeral, and Tune in pinned at the bottom. */
@Composable
fun StationStart(ui: StationUi, onTune: () -> Unit) {
    val colors = Lg.colors
    Column(modifier = Modifier.fillMaxSize()) {
        Poster(
            ink = stationInk(colors.isDark),
            pattern = PosterPattern.RAYS,
            rayCentre = Offset(0.5f, 0.5f),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = Lg.space.gutter, vertical = Lg.space.lg),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                StationRadio(Modifier.fillMaxWidth().height(RADIO_HEIGHT))
                Spacer(Modifier.height(Lg.space.lg))
                Text("Numbers station", style = Lg.type.poster.copy(fontSize = 44.sp, lineHeight = 46.sp))
                Spacer(Modifier.height(Lg.space.sm))
                Text(
                    "A voice reads a number through static. Type what you hear. Three lives.",
                    style = Lg.type.body,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.md),
            verticalArrangement = Arrangement.spacedBy(Lg.space.md),
        ) {
            Row {
                Text(
                    ui.best.toString(),
                    style = Lg.type.poster.copy(fontSize = 72.sp, lineHeight = 74.sp),
                    color = colors.ink,
                    modifier = Modifier.alignByBaseline().semantics { contentDescription = "Best ${ui.best}" },
                )
                Spacer(Modifier.width(Lg.space.sm))
                Text("best", style = Lg.type.heading, color = colors.inkMuted, modifier = Modifier.alignByBaseline())
            }
            when (ui.ttsStatus) {
                TtsStatus.READY -> Unit
                TtsStatus.CHECKING -> CalmPanel("Checking the voice.")
                else -> VoiceRequired(ui.ttsStatus)
            }
            PressButton(text = "Tune in", onClick = onTune, enabled = ui.ttsStatus == TtsStatus.READY)
        }
    }
}

/** The result: a poster numeral on the station blue, the facts on paper, Again pinned at the bottom. */
@Composable
fun StationResultPanel(ui: StationUi, onAgain: () -> Unit, onDone: () -> Unit) {
    val right = ui.answered - ui.missed.size
    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ResultPoster(
                ink = stationInk(Lg.colors.isDark),
                title = "Signal lost",
                score = ui.score,
                best = ui.best,
                newBest = ui.newBest,
                mood = if (ui.newBest) VoronMood.GLAD else VoronMood.IDLE,
            )
            ResultSheet(reward = ui.reward) {
                LabelValue("Right numbers", "$right of ${ui.answered}")
                LabelValue("Highest level", "${ui.highestLevel}. ${StationNumbers.levelName(ui.highestLevel)}")
                Text(
                    if (ui.missed.isEmpty()) "No numbers missed." else "Missed",
                    style = Lg.type.label,
                    color = Lg.colors.inkMuted,
                )
                ui.missed.forEach { round -> MissedLine(russian = round.words, detail = round.shown) }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.sm),
        ) {
            ResultActions(onAgain = onAgain, onDone = onDone)
        }
    }
}

private val RADIO_HEIGHT = 190.dp
