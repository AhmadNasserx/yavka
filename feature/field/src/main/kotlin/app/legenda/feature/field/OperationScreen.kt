package app.legenda.feature.field

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import app.legenda.core.design.Screen
import app.legenda.feature.field.logic.FinishState

/** Cover conversation: a brief, then the scene. A finished scene shows the debrief; a blown one shows a kind panel. */
@Composable
fun OperationScreen(unitId: String, onExit: () -> Unit) {
    val application = LocalContext.current.applicationContext as Application
    val vm: OperationViewModel = viewModel(
        key = "operation:$unitId",
        factory = OperationViewModel.factory(unitId, application),
    )
    val state by vm.ui.collectAsStateWithLifecycle()
    val finish by vm.finish.collectAsStateWithLifecycle()
    val leave: () -> Unit = { vm.leave(onExit) }
    val debrief = finish is FinishState.Done && state.result?.step != null

    BackHandler(onBack = if (debrief) onExit else leave)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.resume() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { vm.pause() }
    LaunchedEffect(state.leaving, finish) {
        if (state.leaving && finish is FinishState.Done) onExit()
    }

    val result = state.result
    val reward = (finish as? FinishState.Done)?.reward
    if (debrief && result != null && reward != null) {
        DebriefContent(
            result = result,
            reward = reward,
            onContinue = onExit,
            onStamp = vm::stamp,
            onTick = vm::tick,
            labelTitle = state.titleRu.takeIf { it.isNotBlank() },
        )
        return
    }

    val game = state.game
    val operation = state.operation
    val actions = OperationActions(
        onGoIn = vm::goIn,
        onLean = vm::lean,
        onChoose = vm::choose,
        onPlayNpc = vm::playNpc,
        onFinishScene = vm::finishScene,
        onTryAgain = vm::tryAgain,
        onLeave = leave,
        onRetrySave = vm::retrySave,
    )
    Screen(
        title = if (state.briefing) "Operation" else state.operation?.title ?: "Operation",
        onBack = leave,
        bottomBar = {
            if (operation != null && game != null && !state.loading && !state.failed) {
                OperationBottom(game, state.briefing, finish, actions)
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading -> CalmPanel(title = "Getting the brief", body = "Loading the operation.")
                state.failed -> CalmPanel(
                    title = "The operation did not load",
                    body = "Check the course files and try again.",
                    primary = "Try again",
                    onPrimary = vm::reload,
                    secondary = "Back",
                    onSecondary = onExit,
                )
                operation == null || game == null -> Unit
                else -> OperationBody(
                    operation = operation,
                    game = game,
                    briefing = state.briefing,
                    actions = actions,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
