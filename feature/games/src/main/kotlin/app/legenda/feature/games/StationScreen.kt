package app.legenda.feature.games

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.design.ChoiceState
import app.legenda.core.design.DebriefContent
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PosterSheet
import app.legenda.core.design.PressButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.Screen
import app.legenda.core.design.StampMark
import app.legenda.core.design.Tile
import app.legenda.core.design.Tone
import app.legenda.core.design.VoronMood
import app.legenda.core.design.VoronSays
import app.legenda.core.design.Waveform
import app.legenda.core.design.stageColor
import app.legenda.feature.games.logic.FinishState
import app.legenda.feature.games.logic.StationGame

/** The numbers station is printed in the blue of stage 4. */
private const val STATION_STAGE = 4

/** Numbers station: a voice reads numbers through static, the learner types them. Three lives, best score. */
@Composable
fun StationScreen(onExit: () -> Unit) {
    val application = LocalContext.current.applicationContext as Application
    val vm: StationViewModel = viewModel(key = "station", factory = StationViewModel.factory(application))
    val state by vm.ui.collectAsStateWithLifecycle()
    val finish by vm.finish.collectAsStateWithLifecycle()
    val reward = (finish as? FinishState.Done)?.reward
    val result = state.result

    BackHandler(onBack = onExit)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.resume() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { vm.pause() }

    if (state.stage == StationStage.OVER && result != null && reward != null) {
        DebriefContent(result = result, reward = reward, onContinue = onExit, onStamp = vm::stamp, onTick = vm::tick)
        return
    }

    Screen(
        title = "Numbers station",
        onBack = onExit,
        bottomBar = { StationBottom(state, vm) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            StationPoster(state)
            PosterSheet(overlap = 20.dp, padding = PaddingValues(Lg.space.gutter)) {
                when (state.stage) {
                    StationStage.INTRO -> StationIntro(state)
                    StationStage.PLAYING -> StationPlay(state, vm)
                    StationStage.OVER -> FinishPanel(finish, vm::retrySave, onExit)
                }
            }
        }
    }
}

@Composable
private fun StationPoster(state: StationUi) {
    val ink = stageColor(STATION_STAGE, Lg.colors.isDark)
    val intro = state.stage == StationStage.INTRO
    Poster(ink = ink, modifier = Modifier.fillMaxWidth(), pattern = PosterPattern.STRIPES) {
        val on = LocalContentColor.current
        Column(
            modifier = Modifier.padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.lg, bottom = 44.dp),
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = if (intro) "Best" else "Score", style = Lg.type.heading, color = on)
                    Text(
                        text = (if (intro) state.best else state.score).toString(),
                        style = Lg.type.poster.copy(
                            fontSize = Lg.type.poster.fontSize * 2,
                            lineHeight = Lg.type.poster.lineHeight * 2,
                        ),
                        color = on,
                    )
                }
                if (!intro) LivesRow(lives = state.lives, max = StationGame.LIVES, lost = on.copy(alpha = 0.3f))
            }
            Spacer(Modifier.height(Lg.space.sm))
            Text(
                text = if (intro) "Six bands, from 0 to 10 up to phone numbers." else "Band: ${state.levelName}",
                style = Lg.type.bodyStrong,
                color = on,
            )
            Spacer(Modifier.height(Lg.space.md))
            Waveform(
                level = if (state.playing) 0.8f else 0.15f,
                active = state.playing,
                modifier = Modifier.fillMaxWidth().height(56.dp),
            )
        }
    }
}

@Composable
private fun StationIntro(state: StationUi) {
    VoronSays(mood = VoronMood.TALKING) {
        Text(
            "A voice reads numbers through the static. Type what you hear. Three misses and the station goes quiet.",
            style = Lg.type.body,
            color = Lg.colors.ink,
        )
    }
    if (!state.voiceReady) {
        Spacer(Modifier.height(Lg.space.md))
        VoiceMissingPanel(state.voice)
    }
}

@Composable
private fun StationPlay(state: StationUi, vm: StationViewModel) {
    val verdict = state.verdict
    val colors = Lg.colors
    Text(
        text = state.typed.ifEmpty { "–" },
        style = Lg.type.poster,
        color = if (state.typed.isEmpty()) colors.inkMuted else colors.ink,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(Lg.space.sm))
    if (verdict != null) {
        val right = verdict.correct
        LiveLine(
            text = when {
                right && verdict.levelUp -> "Right. New band: ${state.levelName}."
                right -> "Right."
                else -> "Not quite. It was ${verdict.transmission.shown}."
            },
            color = verdictColor(right, colors),
        )
        Spacer(Modifier.height(Lg.space.xs))
        RussianText(text = verdict.transmission.spoken)
        if (right && verdict.levelUp) {
            Spacer(Modifier.height(Lg.space.md))
            StampMark(text = "Band up", color = colors.mustardEdge)
        }
    } else {
        StationKeypad(onDigit = vm::type, onErase = vm::erase, enabled = state.canType)
        if (!state.voiceReady) {
            Spacer(Modifier.height(Lg.space.md))
            VoiceMissingPanel(state.voice)
        }
    }
}

@Composable
private fun StationKeypad(onDigit: (Char) -> Unit, onErase: () -> Unit, enabled: Boolean) {
    val look = if (enabled) ChoiceState.IDLE else ChoiceState.DIMMED
    Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
        listOf("123", "456", "789").forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
                row.forEach { digit ->
                    Tile(text = digit.toString(), onClick = { onDigit(digit) }, modifier = Modifier.weight(1f), state = look)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
            Box(Modifier.weight(1f))
            Tile(text = "0", onClick = { onDigit('0') }, modifier = Modifier.weight(1f), state = look)
            Tile(text = "Erase", onClick = onErase, modifier = Modifier.weight(1f), state = look)
        }
    }
}

@Composable
private fun StationBottom(state: StationUi, vm: StationViewModel) {
    when (state.stage) {
        StationStage.INTRO -> PinnedBar {
            PressButton(text = "Tune in", onClick = vm::start, enabled = state.voiceReady, icon = LgIcon.RADIO)
        }
        StationStage.PLAYING -> PinnedBar {
            if (state.verdict != null) {
                PressButton(text = if (state.lives <= 0) "See the result" else "Next number", onClick = vm::next)
            } else {
                PressButton(text = "Check", onClick = vm::check, enabled = state.canCheck, icon = LgIcon.CHECK)
                Spacer(Modifier.height(Lg.space.sm))
                PressButton(
                    text = if (state.playing) "Listening" else "Listen again",
                    onClick = vm::play,
                    enabled = !state.playing && state.voiceReady,
                    tone = Tone.PLAIN,
                    icon = LgIcon.SPEAKER,
                )
            }
        }
        StationStage.OVER -> if (state.newBest) {
            PinnedBar { StampMark(text = "New best", modifier = Modifier.align(Alignment.CenterHorizontally)) }
        }
    }
}
