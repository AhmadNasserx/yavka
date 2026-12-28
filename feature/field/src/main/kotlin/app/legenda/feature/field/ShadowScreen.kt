package app.legenda.feature.field

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.design.DebriefContent
import app.legenda.core.design.Lg
import app.legenda.core.design.Panel
import app.legenda.core.design.Screen
import app.legenda.feature.field.logic.FinishState

/** Shadowing. With no unit, the learner chooses learned sentences or one unit. */
@Composable
fun ShadowScreen(unitId: String?, onExit: () -> Unit) {
    val application = LocalContext.current.applicationContext as Application
    val vm: ShadowViewModel = viewModel(
        key = "shadow:${unitId ?: "all"}",
        factory = ShadowViewModel.factory(unitId, application),
    )
    val state by vm.ui.collectAsStateWithLifecycle()
    val finish by vm.finish.collectAsStateWithLifecycle()
    val leave: () -> Unit = { vm.leave(onExit) }
    val result = state.result
    val reward = (finish as? FinishState.Done)?.reward

    BackHandler(onBack = if (reward != null) onExit else leave)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.resume() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { vm.pause() }
    LaunchedEffect(state.leaving, finish) {
        if (state.leaving && finish is FinishState.Done) onExit()
    }

    if (state.stage == ShadowStage.DONE && result != null && reward != null) {
        DebriefContent(
            result = result,
            reward = reward,
            onContinue = onExit,
            onStamp = vm::stamp,
            onTick = vm::tick,
        )
        return
    }

    val title = when (state.stage) {
        ShadowStage.RUN -> state.runTitle.ifBlank { "Shadowing" }
        else -> "Shadowing"
    }
    Screen(
        title = title,
        onBack = leave,
        bottomBar = {
            if (state.stage == ShadowStage.RUN) ShadowBottom(state, shadowActions(vm))
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (state.stage) {
                ShadowStage.LOADING -> CalmPanel(title = "Getting ready", body = "Loading your sentences.")
                ShadowStage.FAILED -> CalmPanel(
                    title = "The sentences did not load",
                    body = "Check the course files and try again.",
                    primary = "Try again",
                    onPrimary = vm::reload,
                    secondary = "Back",
                    onSecondary = onExit,
                )
                ShadowStage.EMPTY -> CalmPanel(
                    title = "Nothing learned yet",
                    body = "Shadowing uses sentences from lessons you have done. Finish a lesson first, then come back.",
                    primary = "Back",
                    onPrimary = onExit,
                )
                ShadowStage.CHOOSE -> ChooseList(state.options, vm::choose)
                ShadowStage.RUN -> ShadowBody(state = state, actions = shadowActions(vm), modifier = Modifier.fillMaxSize())
                ShadowStage.DONE -> FinishPanel(finish, vm::retrySave, onExit)
            }
        }
    }
}

private fun shadowActions(vm: ShadowViewModel) = ShadowActions(
    onListen = vm::listen,
    onAgain = vm::again,
    onAlong = vm::speakAlong,
    onSpokeAlong = vm::spokeAlong,
    onSayAlone = vm::sayAlone,
    onStop = vm::stop,
    onRate = vm::setRate,
    onNext = vm::next,
)

@Composable
private fun ChooseList(options: List<ShadowOption>, onChoose: (ShadowOption) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Lg.space.gutter, vertical = Lg.space.sm),
    ) {
        Caption("Say each phrase along with the voice, then alone if you like.")
        Spacer(Modifier.height(Lg.space.md))
        options.forEach { option ->
            Panel(onClick = { onChoose(option) }) {
                PanelTitle(option.title)
                Caption(option.detail)
            }
            Spacer(Modifier.height(Lg.space.sm))
        }
    }
}

@Composable
private fun FinishPanel(finish: FinishState, onRetry: () -> Unit, onExit: () -> Unit) {
    when (finish) {
        is FinishState.Failed -> CalmPanel(
            title = "This run did not save",
            body = finish.message,
            primary = "Try again",
            onPrimary = onRetry,
            secondary = "Leave without saving",
            onSecondary = onExit,
        )
        else -> Caption("Saving this run.", Modifier.gutter())
    }
}
