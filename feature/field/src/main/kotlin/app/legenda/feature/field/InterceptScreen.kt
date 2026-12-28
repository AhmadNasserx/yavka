package app.legenda.feature.field

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import app.legenda.core.design.DebriefContent
import app.legenda.core.design.Screen
import app.legenda.feature.field.logic.FinishState

/** The radio intercept: a whole exchange through static, questions, then the transcript and the debrief. */
@Composable
fun InterceptScreen(unitId: String, onExit: () -> Unit) {
    val application = LocalContext.current.applicationContext as Application
    val vm: InterceptViewModel = viewModel(
        key = "intercept:$unitId",
        factory = InterceptViewModel.factory(unitId, application),
    )
    val state by vm.ui.collectAsStateWithLifecycle()
    val finish by vm.finish.collectAsStateWithLifecycle()
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    val close: () -> Unit = { if (state.hasProgress) confirmLeave = true else onExit() }

    BackHandler(onBack = close)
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
            labelTitle = state.titleRu.takeIf { it.isNotBlank() },
        )
        return
    }

    val actions = InterceptActions(
        onListen = vm::listen,
        onStop = vm::stopPlayback,
        onPlayLine = vm::playLine,
        onTranscript = vm::workFromTranscript,
        onTranslations = vm::setTranslations,
        onAnswer = vm::answer,
        onNext = vm::nextQuestion,
        onFinish = vm::finish,
        onRetrySave = vm::retrySave,
    )
    Screen(
        title = "Radio intercept",
        onBack = close,
        bottomBar = {
            if (!state.loading && !state.failed) InterceptBottom(state, finish, actions)
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading -> CalmPanel(title = "Tuning in", body = "Loading the intercept.")
                state.failed -> CalmPanel(
                    title = "The intercept did not load",
                    body = "Check the course files and try again.",
                    primary = "Try again",
                    onPrimary = vm::reload,
                    secondary = "Back",
                    onSecondary = onExit,
                )
                else -> InterceptBody(state = state, actions = actions, modifier = Modifier.fillMaxSize())
            }
        }
    }
    if (confirmLeave) {
        LeaveDialog(
            title = "Leave the intercept?",
            body = "Your answers so far will not be saved. You can start it again from the beginning.",
            confirm = "Leave",
            dismiss = "Stay",
            onConfirm = onExit,
            onDismiss = { confirmLeave = false },
        )
    }
}
