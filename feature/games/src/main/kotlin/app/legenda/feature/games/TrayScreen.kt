package app.legenda.feature.games

import android.app.Application
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.remember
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
import app.legenda.core.design.LabelValue
import app.legenda.core.design.Lg
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PressButton
import app.legenda.core.design.ProgressStrip
import app.legenda.core.design.Screen
import app.legenda.core.design.VoronMood
import app.legenda.core.engine.model.TrayItem
import app.legenda.feature.games.tray.TrayGame

/**
 * Kim's game: memorise the tray, then answer three questions a round. Touch exploration removes the
 * time limit. The start and the memorise board are mustard posters; questions are calm paper.
 */
@Composable
fun TrayScreen(onExit: () -> Unit) {
    val application = LocalContext.current.applicationContext as Application
    val viewModel: TrayViewModel = viewModel(factory = TrayViewModel.factory(application))
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val touch = touchExplorationOn()
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.pause() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.resume() }

    Screen(title = "Kim's tray", onBack = onExit) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (ui.phase) {
                TrayPhase.LOADING -> Frame { CalmPanel("Laying out the tray.") }
                TrayPhase.FAILED -> Frame { CalmPanel(ui.error.orEmpty(), "Try again", viewModel::load) }
                TrayPhase.START -> TrayStart(ui, onLook = { viewModel.start(touch) })
                TrayPhase.MEMORISE -> TrayMemorise(ui, onTap = viewModel::tapItem, onReady = viewModel::ready)
                TrayPhase.QUESTION, TrayPhase.REVEAL -> TrayQuestions(
                    ui = ui,
                    onAnswer = viewModel::answer,
                    onNext = viewModel::next,
                    onReplay = viewModel::replayTarget,
                )
                TrayPhase.SAVING -> Frame { CalmPanel("Saving the game.") }
                TrayPhase.SAVE_FAILED -> Frame { CalmPanel(ui.error.orEmpty(), "Try again", viewModel::retry) }
                TrayPhase.RESULT -> TrayResultPanel(ui, onAgain = { viewModel.start(touch) }, onDone = onExit)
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

@Composable
private fun touchExplorationOn(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true
    }
}

/** Start: a mustard poster with the tray drawn across it, the best score as a numeral, Look pinned at the bottom. */
@Composable
fun TrayStart(ui: TrayUi, onLook: () -> Unit) {
    val colors = Lg.colors
    Column(modifier = Modifier.fillMaxSize()) {
        Poster(
            ink = colors.mustard,
            pattern = PosterPattern.STRIPES,
            rayCentre = Offset(0.5f, 0.5f),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = Lg.space.gutter, vertical = Lg.space.lg),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TrayIllustration(Modifier.fillMaxWidth().height(ILLUSTRATION_HEIGHT).settleIn(0))
                Spacer(Modifier.height(Lg.space.lg))
                Text("Kim's tray", style = Lg.type.poster.copy(fontSize = 44.sp, lineHeight = 46.sp))
                Spacer(Modifier.height(Lg.space.sm))
                Text(
                    "Items sit on a tray for a few seconds. Then three questions a round. Three lives.",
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
            VoiceNotice(ui.ttsStatus)
            PressButton(text = "Look", onClick = onLook)
        }
    }
}

/** Memorise: the header on mustard, the tray filling the width below, Ready pinned at the bottom. */
@Composable
fun TrayMemorise(ui: TrayUi, onTap: (TrayItem) -> Unit, onReady: () -> Unit) {
    val round = ui.round ?: return
    Column(modifier = Modifier.fillMaxSize()) {
        Poster(ink = Lg.colors.mustard, pattern = PosterPattern.STRIPES, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.md),
                verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
            ) {
                TrayHeader(ui)
                if (ui.timed) {
                    Text("Memorise them. Tap an item to hear it.", style = Lg.type.heading)
                    ProgressStrip(
                        progress = ui.leftMs.toFloat() / round.memoriseMs.coerceAtLeast(1L),
                        color = Lg.colors.ink,
                    )
                } else {
                    Text("Take your time. Tap an item to hear it, then Ready.", style = Lg.type.heading)
                }
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = Lg.space.gutter, vertical = Lg.space.md),
            contentAlignment = Alignment.Center,
        ) {
            TrayTable(items = round.items, showWords = true, covered = false, onTap = onTap)
        }
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.md)) {
            PressButton(text = "Ready", onClick = onReady)
        }
    }
}

@Composable
internal fun TrayHeader(ui: TrayUi) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        LivesMarks(lives = ui.lives, total = TrayGame.LIVES)
        Spacer(Modifier.weight(1f))
        Text("Round ${ui.roundNumber}", style = Lg.type.bodyStrong)
        Spacer(Modifier.width(Lg.space.md))
        Text("Score ${ui.score}", style = Lg.type.label)
    }
}

@Composable
fun TrayResultPanel(ui: TrayUi, onAgain: () -> Unit, onDone: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ResultPoster(
                ink = Lg.colors.mustard,
                title = "Tray closed",
                score = ui.score,
                best = ui.best,
                newBest = ui.newBest,
                mood = if (ui.newBest) VoronMood.GLAD else VoronMood.IDLE,
            )
            ResultSheet(reward = ui.reward) {
                LabelValue("Right answers", "${ui.correct} of ${ui.answered}")
                LabelValue("Rounds played", ui.roundNumber.toString())
                Text(
                    if (ui.missed.isEmpty()) "Nothing missed." else "Missed",
                    style = Lg.type.label,
                    color = Lg.colors.inkMuted,
                )
                ui.missed.forEach { item -> MissedLine(russian = item.ru, detail = item.en) }
            }
        }
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.sm)) {
            ResultActions(onAgain = onAgain, onDone = onDone)
        }
    }
}

private val ILLUSTRATION_HEIGHT = 200.dp
