package app.legenda.feature.field

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.audio.TtsStatus
import app.legenda.core.design.DebriefContent
import app.legenda.core.design.Lg
import app.legenda.core.design.Screen
import app.legenda.core.engine.model.Island
import app.legenda.feature.field.logic.FinishState
import app.legenda.feature.field.logic.IslandRehearsal
import app.legenda.feature.field.logic.RehearsalPhase

/** One island, rehearsed in steps: choose, read, fade, from memory, then own it. */
@Composable
fun IslandScreen(islandId: String, onExit: () -> Unit) {
    val application = LocalContext.current.applicationContext as Application
    val vm: IslandViewModel = viewModel(
        key = "island:$islandId",
        factory = IslandViewModel.factory(islandId, application),
    )
    val state by vm.ui.collectAsStateWithLifecycle()
    val finish by vm.finish.collectAsStateWithLifecycle()
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    val leave: () -> Unit = { if (state.hasProgress) confirmLeave = true else onExit() }
    val back: () -> Unit = { if (!vm.stepBack()) leave() }

    BackHandler(onBack = back)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.resume() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { vm.pause() }

    val result = state.result
    val reward = (finish as? FinishState.Done)?.reward
    if (result != null && reward != null) {
        DebriefContent(
            result = result,
            reward = reward,
            onContinue = onExit,
            onStamp = vm::stamp,
            onTick = vm::tick,
        )
        return
    }

    val ready = state.island != null && state.rehearsal != null && state.profile != null
    Screen(
        title = state.island?.title ?: "Island",
        onBack = back,
        bottomBar = {
            if (ready) IslandBottom(vm, state, finish)
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            val island = state.island
            val profile = state.profile
            val rehearsal = state.rehearsal
            when {
                state.loading -> CalmPanel(title = "Getting the island", body = "Loading the passage.")
                state.failed -> CalmPanel(
                    title = "The island did not load",
                    body = "Check the course files and try again.",
                    primary = "Try again",
                    onPrimary = vm::reload,
                    secondary = "Back",
                    onSecondary = onExit,
                )
                profile == null -> CalmPanel(
                    title = "No legend yet",
                    body = "Open the legend first, so that the island can be filled in with your details.",
                    secondary = "Back",
                    onSecondary = onExit,
                )
                island != null && rehearsal != null -> IslandBody(vm, island, state, rehearsal, finish)
            }
        }
    }
    if (confirmLeave) {
        LeaveDialog(
            title = "Leave the rehearsal?",
            body = "The lines you have said from memory will not be counted. You can start the island again.",
            confirm = "Leave",
            dismiss = "Stay",
            onConfirm = onExit,
            onDismiss = { confirmLeave = false },
        )
    }
}

@Composable
private fun IslandBody(vm: IslandViewModel, island: Island, state: IslandUi, rehearsal: IslandRehearsal, finish: FinishState) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = Lg.space.gutter, vertical = Lg.space.sm)) {
        Caption("When to use it: ${island.whenToUse}")
        Spacer(Modifier.height(Lg.space.sm))
        StepStrip(stepLabels(state), stepIndex(state, rehearsal))
        Spacer(Modifier.height(Lg.space.md))
        when {
            state.choosing -> ChooseBody(island, state.profile?.slots.orEmpty(), vm::choose, Modifier.weight(1f))
            rehearsal.phase == RehearsalPhase.READ -> Column(modifier = Modifier.weight(1f)) {
                if (state.voice != TtsStatus.READY) {
                    VoiceMissingPanel(status = state.voice)
                    Spacer(Modifier.height(Lg.space.md))
                }
                ReadBody(
                    ru = state.ru,
                    en = state.en,
                    playing = state.playing,
                    voiceReady = state.voiceReady,
                    onPlay = vm::playLine,
                    onPlayAll = vm::playAll,
                    onStop = vm::stopPlayback,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            rehearsal.phase == RehearsalPhase.FADE -> FadeBody(
                islandId = island.id,
                ru = state.ru,
                en = state.en,
                pass = rehearsal.fadePass,
                peeked = rehearsal.peeked,
                onPeek = vm::togglePeek,
                modifier = Modifier.weight(1f),
            )
            rehearsal.phase == RehearsalPhase.RECALL -> RecallBody(recallState(state, rehearsal, island), Modifier.weight(1f))
            else -> Column(modifier = Modifier.weight(1f)) {
                DoneBody(
                    managed = rehearsal.managed,
                    lines = rehearsal.lineCount,
                    owned = state.owned,
                    onOwn = vm::toggleOwned,
                )
                FinishFailure(finish, vm::retrySave)
            }
        }
    }
}

@Composable
private fun IslandBottom(vm: IslandViewModel, state: IslandUi, finish: FinishState) {
    val requestMicrophone = rememberMicrophone(onGranted = vm::speakLine, onDenied = {})
    val rehearsal = state.rehearsal ?: return
    val island = state.island ?: return
    when {
        state.choosing -> ChooseBottom(onNext = vm::startReading)
        rehearsal.phase == RehearsalPhase.READ -> ReadBottom(onFade = vm::startFade)
        rehearsal.phase == RehearsalPhase.FADE -> FadeBottom(pass = rehearsal.fadePass, onNext = vm::nextFadePass)
        rehearsal.phase == RehearsalPhase.RECALL -> RecallBottom(
            state = recallState(state, rehearsal, island),
            actions = RecallActions(
                onSpeak = vm::speakLine,
                onStop = vm::stopListening,
                onShow = vm::reveal,
                onRate = vm::rateGotIt,
                onAdvance = vm::advance,
            ),
            lastLine = rehearsal.cursor + 1 >= rehearsal.lineCount,
            requestMicrophone = requestMicrophone,
        )
        else -> DoneBottom(finish = finish, onFinish = vm::finish, onRetry = vm::retrySave)
    }
}

private fun recallState(state: IslandUi, rehearsal: IslandRehearsal, island: Island) = RecallState(
    rehearsal = rehearsal,
    ru = state.ru,
    en = state.en,
    cue = island.whenToUse,
    speakOn = state.speakOn,
    listening = state.listening,
    level = state.level,
    score = state.score,
    note = state.speechNote,
)

@Composable
private fun FinishFailure(finish: FinishState, onRetry: () -> Unit) {
    when (finish) {
        is FinishState.Failed -> {
            Spacer(Modifier.height(Lg.space.md))
            CalmPanel(title = "This rehearsal did not save", body = finish.message, primary = "Try saving again", onPrimary = onRetry, modifier = Modifier)
        }
        FinishState.Saving -> {
            Spacer(Modifier.height(Lg.space.md))
            Caption("Saving this rehearsal.")
        }
        else -> Unit
    }
}

private fun stepLabels(state: IslandUi): List<String> =
    if (state.hasSlots) listOf("Choose", "Read", "Fade", "From memory", "Done") else listOf("Read", "Fade", "From memory", "Done")

private fun stepIndex(state: IslandUi, rehearsal: IslandRehearsal): Int {
    if (state.choosing) return 0
    val phase = when (rehearsal.phase) {
        RehearsalPhase.READ -> 0
        RehearsalPhase.FADE -> 1
        RehearsalPhase.RECALL -> 2
        RehearsalPhase.DONE -> 3
    }
    return phase + if (state.hasSlots) 1 else 0
}
