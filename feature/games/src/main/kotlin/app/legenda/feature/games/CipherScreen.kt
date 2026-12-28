package app.legenda.feature.games

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.design.DebriefContent
import app.legenda.core.design.Lg
import app.legenda.core.design.Panel
import app.legenda.core.design.PressButton
import app.legenda.core.design.ProgressStrip
import app.legenda.core.design.QuietButton
import app.legenda.core.design.Screen
import app.legenda.core.design.Voron
import app.legenda.core.design.VoronMood
import app.legenda.feature.games.cipher.DecodeItem
import app.legenda.feature.games.cipher.LetterCard
import app.legenda.feature.games.cipher.Quiz

/** A guided session on one letter group: intro, letter cards with quick tests, decode words, then the debrief. */
@Composable
fun CipherScreen(groupId: String, onExit: () -> Unit) {
    val application = LocalContext.current.applicationContext as Application
    val viewModel: CipherViewModel = viewModel(
        key = "cipher:$groupId",
        factory = CipherViewModel.factory(application, groupId),
    )
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val leave: () -> Unit = { if (viewModel.requestLeave()) onExit() }
    BackHandler(onBack = leave)
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.pause() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.resume() }

    val result = ui.result
    val reward = ui.reward
    if (ui.phase == CipherPhase.DEBRIEF && result != null && reward != null) {
        DebriefContent(result = result, reward = reward, onContinue = onExit)
    } else {
        Screen(title = ui.title.ifEmpty { "Cipher" }, onBack = leave) { padding ->
            CipherBody(padding, ui, viewModel, onLeaveNow = onExit)
        }
    }
}

@Composable
private fun CipherBody(padding: PaddingValues, ui: CipherUi, viewModel: CipherViewModel, onLeaveNow: () -> Unit) {
    if (ui.phase == CipherPhase.INTRO) {
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            CipherIntro(ui, onStart = viewModel::start)
        }
        return
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(horizontal = Lg.space.gutter, vertical = Lg.space.md),
        verticalArrangement = Arrangement.spacedBy(Lg.space.md),
    ) {
        if (ui.confirmLeave) {
            LeaveConfirm(onKeep = viewModel::keepGoing, onLeave = onLeaveNow)
        }
        when (ui.phase) {
            CipherPhase.LOADING -> CalmPanel("Opening the letters.")
            CipherPhase.FAILED -> CalmPanel(ui.error.orEmpty(), "Try again", viewModel::load)
            CipherPhase.RUNNING -> CipherRunning(ui, viewModel)
            CipherPhase.SAVING -> CalmPanel("Saving this group.")
            CipherPhase.SAVE_FAILED -> CalmPanel(ui.error.orEmpty(), "Try again", viewModel::retry)
            CipherPhase.INTRO, CipherPhase.DEBRIEF -> Unit
        }
    }
}

@Composable
private fun ColumnScope.CipherRunning(ui: CipherUi, viewModel: CipherViewModel) {
    val fraction = if (ui.size == 0) 0f else ui.finished.toFloat() / ui.size
    Row(verticalAlignment = Alignment.CenterVertically) {
        Voron(mood = if (ui.speaking) VoronMood.TALKING else VoronMood.IDLE, modifier = Modifier.size(40.dp))
        Spacer(Modifier.width(Lg.space.sm))
        ProgressStrip(progress = fraction, modifier = Modifier.weight(1f))
        if (ui.combo >= COMBO_NOTE) {
            Spacer(Modifier.width(Lg.space.sm))
            Text("${ui.combo} in a row", style = Lg.type.label, color = Lg.colors.inkMuted)
        }
    }
    VoiceNotice(ui.ttsStatus)
    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        when (val item = ui.item) {
            is LetterCard -> LetterCardView(
                letter = item.letter,
                onPlay = viewModel::playExample,
                onNext = viewModel::next,
            )
            is Quiz -> QuizView(
                quiz = item,
                verdict = ui.verdict,
                onChoose = viewModel::choose,
                onNext = viewModel::next,
            )
            is DecodeItem -> DecodeView(
                item = item,
                verdict = ui.verdict,
                onChoose = viewModel::choose,
                onNext = viewModel::next,
                onPlay = { viewModel.playExample(item.word.ru) },
            )
            null -> Unit
        }
    }
}

@Composable
private fun LeaveConfirm(onKeep: () -> Unit, onLeave: () -> Unit) {
    Panel {
        Text("Leave this group?", style = Lg.type.heading, color = Lg.colors.ink)
        Spacer(Modifier.height(Lg.space.xs))
        Text(
            "Leaving now loses the answers so far.",
            style = Lg.type.body,
            color = Lg.colors.ink,
        )
        Spacer(Modifier.height(Lg.space.md))
        PressButton(text = "Keep going", onClick = onKeep)
        QuietButton(text = "Leave", onClick = onLeave, modifier = Modifier.fillMaxWidth())
    }
}

private const val COMBO_NOTE = 3
