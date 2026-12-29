package app.legenda.feature.session

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.audio.TtsStatus
import app.legenda.core.design.LocalReduceMotion
import app.legenda.core.design.Lg
import app.legenda.core.design.PressButton
import app.legenda.core.design.PronunciationText
import app.legenda.core.design.RussianText
import app.legenda.core.design.Screen
import app.legenda.core.design.SpeakerButton
import app.legenda.core.design.VerdictSheet
import app.legenda.core.engine.nav.Navigate
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.Exercise
import app.legenda.core.engine.session.SessionKind

/** One practice session: items, verdicts, the result and the debrief. Leaving it runs [onExit]. */
@Composable
fun SessionScreen(route: Route.Session, navigate: Navigate, onExit: () -> Unit) {
    val application = LocalContext.current.applicationContext as Application
    val vm: SessionViewModel = viewModel(key = "session:$route", factory = SessionViewModel.factory(route, application))
    SessionScreen(vm = vm, onExit = onExit)
}

/** The session screen for a ViewModel the caller owns. */
@Composable
fun SessionScreen(vm: SessionViewModel, onExit: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { vm.pause() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.resume() }
    val close: () -> Unit = { if (vm.requestClose()) onExit() }
    BackHandler(onBack = close)

    val result = ui.result
    val reward = ui.reward
    if (ui.phase == Phase.DEBRIEF && result != null && reward != null) {
        DebriefHost(
            result = result,
            reward = reward,
            examPassed = ui.examPassed,
            examNextStage = ui.examNextStage,
            onStamp = vm::stamp,
            onTick = vm::tick,
            onContinue = onExit,
        )
        return
    }
    SessionFrame(ui = ui, vm = vm, onClose = close, onExit = onExit)
    if (ui.confirmClose) {
        LeaveDialog(onKeepGoing = vm::dismissClose, onLeave = onExit)
    }
}

@Composable
private fun SessionFrame(ui: SessionUi, vm: SessionViewModel, onClose: () -> Unit, onExit: () -> Unit) {
    Screen(
        title = null,
        onBack = null,
        bottomBar = {
            when (ui.phase) {
                Phase.RUNNING -> SessionBottom(ui, vm)
                Phase.START -> Box(Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.md)) {
                    PressButton(text = "Begin", onClick = vm::begin)
                }
                else -> Unit
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            SessionTopBar(ui = ui, showProgress = ui.phase == Phase.RUNNING, onClose = onClose)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (ui.phase) {
                    Phase.LOADING -> LoadingPanel()
                    Phase.FAILED -> FailedPanel(message = ui.message.orEmpty(), onRetry = vm::load, onBack = onExit)
                    Phase.EMPTY -> EmptyPanel(message = ui.message.orEmpty(), onBack = onExit)
                    Phase.START -> ExamStart(stage = ui.examStage ?: 1, questions = ui.examQuestions)
                    Phase.SAVING -> StatePanel(message = "Saving your session.")
                    Phase.SAVE_FAILED -> SaveFailedPanel(
                        message = ui.message ?: "This session did not save. Your answers are kept.",
                        onRetry = vm::retrySave,
                        onLeave = onExit,
                    )
                    Phase.RUNNING -> RunningItem(ui = ui, vm = vm)
                    Phase.DEBRIEF -> Unit
                }
            }
        }
    }
}

/** Slides the next item in by 24 dp and fades it; with reduced motion only the fade remains. */
@Composable
private fun RunningItem(ui: SessionUi, vm: SessionViewModel) {
    val reduceMotion = LocalReduceMotion.current
    val offset = with(LocalDensity.current) { SLIDE.roundToPx() }
    val voiceMissing = ui.ttsStatus == TtsStatus.MISSING_VOICE || ui.ttsStatus == TtsStatus.UNAVAILABLE
    AnimatedContent(
        targetState = ui.presentation,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(tween(160)) togetherWith fadeOut(tween(120))
            } else {
                (fadeIn(tween(200)) + slideInHorizontally(tween(220)) { offset }) togetherWith fadeOut(tween(120))
            }
        },
        label = "session item",
    ) { presentation ->
        val item = if (presentation == ui.presentation) ui.item else null
        if (item != null) {
            CompositionLocalProvider(LocalVoiceMissing provides voiceMissing) {
                ItemBody(item = item, ui = ui, vm = vm)
            }
        }
    }
}

@Composable
private fun ItemBody(item: Exercise, ui: SessionUi, vm: SessionViewModel) {
    val onPlay: (String, Boolean) -> Unit = { text, slow -> vm.play(text, slow) }
    val outcome = ui.outcome
    when (item) {
        is Exercise.Teach -> TeachCard(item = item, onPlay = onPlay)
        is Exercise.PickMeaning -> MeaningItem(item = item, outcome = outcome, onChoose = vm::choose, onPlay = onPlay)
        is Exercise.PickRussian -> RussianChoiceItem(item = item, outcome = outcome, onChoose = vm::choose)
        is Exercise.ListenPick -> ListenItem(
            item = item,
            outcome = outcome,
            ttsStatus = ui.ttsStatus,
            onChoose = vm::choose,
            onPlay = onPlay,
        )
        is Exercise.TypeWord -> TypeItem(
            item = item,
            typed = ui.typed,
            answered = outcome != null,
            showHint = ui.kind != SessionKind.EXAM,
            onLetter = vm::typeLetter,
            onSpace = vm::typeSpace,
            onDelete = vm::deleteLetter,
            onHint = vm::hint,
        )
        is Exercise.Match -> MatchItem(item = item, ui = ui, onLeft = vm::tapLeft, onRight = vm::tapRight)
        is Exercise.Build -> BuildItem(
            item = item,
            ui = ui,
            onPlace = vm::placeTile,
            onReturn = vm::returnTile,
            onPlay = onPlay,
        )
        is Exercise.Cloze -> ClozeItem(item = item, outcome = outcome, onChoose = vm::choose, onPlay = onPlay)
        is Exercise.Speak -> SpeakItem(
            item = item,
            ui = ui,
            onListen = vm::listen,
            onStop = vm::stopListening,
            onMicDenied = vm::microphoneDenied,
            onCantTalk = vm::cantTalk,
            onRate = vm::rateSpeech,
            onPlay = onPlay,
        )
        is Exercise.DrillCard ->
            if (ui.showModel) {
                ModelCard(item = item, onStart = vm::startDrill)
            } else {
                DrillItem(item = item, ui = ui, onChoose = vm::choose, onTimeout = vm::timeout, onTick = vm::tick)
            }
    }
}

/** The one primary action: the verdict sheet after an answer, otherwise the item's own button, if it has one. */
@Composable
private fun SessionBottom(ui: SessionUi, vm: SessionViewModel) {
    val item = ui.item ?: return
    val outcome = ui.outcome
    if (outcome != null) {
        val text = verdictText(item, outcome, ui.praise)
        VerdictSheet(
            visible = true,
            correct = outcome.correct,
            title = showRu(text.title),
            detail = text.detail?.let { showRu(it) },
            onContinue = vm::next,
            extra = { VerdictExtras(text = text, onPlay = { vm.play(it) }) },
        )
        return
    }
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = Lg.space.gutter, vertical = Lg.space.md)) {
        when {
            item is Exercise.Teach -> PressButton(text = "Got it", onClick = vm::gotIt)
            item is Exercise.TypeWord -> PressButton(
                text = "Check",
                onClick = vm::checkTyped,
                enabled = ui.typed.isNotBlank(),
            )
            item is Exercise.Build -> PressButton(
                text = "Check",
                onClick = vm::checkBuild,
                enabled = ui.placed.size == item.answer.size,
            )
        }
    }
}

/** The right answer, a play button for it, and for a match the pairs that were swapped. */
@Composable
private fun ColumnScope.VerdictExtras(text: VerdictText, onPlay: (String) -> Unit) {
    val colors = Lg.colors
    val answer = text.answerRu
    if (answer != null) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Lg.space.xs)) {
                RussianText(answer, style = Lg.type.russian, color = colors.ink)
                PronunciationText(ru = answer)
                text.answerEn?.let { Text(it, style = Lg.type.body, color = colors.inkMuted) }
            }
            text.playRu?.let { ru ->
                SpeakerButton(onClick = { onPlay(ru) }, contentDescription = "Play answer")
            }
        }
    }
    text.pairs.forEach { (ru, en) ->
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RussianText(ru, style = Lg.type.bodyStrong, color = colors.ink)
            Spacer(Modifier.width(Lg.space.sm))
            Text(en, style = Lg.type.body, color = colors.inkMuted)
        }
    }
}

@Composable
private fun LeaveDialog(onKeepGoing: () -> Unit, onLeave: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeepGoing,
        title = { Text("Leave this session?", style = Lg.type.heading, color = Lg.colors.ink) },
        text = {
            Text(
                "Words you have answered are saved. This session will not count toward your progress.",
                style = Lg.type.body,
                color = Lg.colors.ink,
            )
        },
        confirmButton = { TextButton(onClick = onLeave) { Text("Leave", style = Lg.type.label) } },
        dismissButton = { TextButton(onClick = onKeepGoing) { Text("Keep going", style = Lg.type.label) } },
    )
}


private val SLIDE = 24.dp
