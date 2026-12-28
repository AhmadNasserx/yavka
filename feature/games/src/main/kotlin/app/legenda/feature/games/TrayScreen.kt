package app.legenda.feature.games

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.design.ChoiceCard
import app.legenda.core.design.ChoiceState
import app.legenda.core.design.DebriefContent
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PosterSheet
import app.legenda.core.design.PressButton
import app.legenda.core.design.ProgressStrip
import app.legenda.core.design.RussianText
import app.legenda.core.design.Screen
import app.legenda.core.design.StampMark
import app.legenda.core.design.Tone
import app.legenda.core.design.VoronMood
import app.legenda.core.design.VoronSays
import app.legenda.core.engine.model.TrayItem
import app.legenda.feature.games.logic.FinishState
import app.legenda.feature.games.logic.TrayAsk
import app.legenda.feature.games.logic.TrayGame
import app.legenda.feature.games.logic.TrayRound

private const val TRAY_COLUMNS = 3

/** Kim's tray: look at the objects, the cloth comes down, answer one question. Three misses end the run. */
@Composable
fun TrayScreen(onExit: () -> Unit) {
    val application = LocalContext.current.applicationContext as Application
    val vm: TrayViewModel = viewModel(key = "tray", factory = TrayViewModel.factory(application))
    val state by vm.ui.collectAsStateWithLifecycle()
    val finish by vm.finish.collectAsStateWithLifecycle()
    val reward = (finish as? FinishState.Done)?.reward
    val result = state.result

    BackHandler(onBack = onExit)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.resume() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { vm.pause() }

    if (state.stage == TrayStage.OVER && result != null && reward != null) {
        DebriefContent(result = result, reward = reward, onContinue = onExit, onStamp = vm::stamp, onTick = vm::tick)
        return
    }

    Screen(title = "Kim's tray", onBack = onExit, bottomBar = { TrayBottom(state, vm) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            when (state.stage) {
                TrayStage.LOADING -> CalmPanel(title = "Laying the tray", body = "Loading the objects.")
                TrayStage.FAILED -> CalmPanel(
                    title = "The tray did not load",
                    body = "Check the course files and try again.",
                    primary = "Try again",
                    onPrimary = vm::reload,
                    secondary = "Back",
                    onSecondary = onExit,
                )
                else -> {
                    TrayPoster(state)
                    PosterSheet(overlap = 20.dp, padding = PaddingValues(Lg.space.gutter)) {
                        when (state.stage) {
                            TrayStage.INTRO -> TrayIntro()
                            TrayStage.LOOK -> Caption("Remember what is on the tray and where. The cloth comes down when the strip runs out.")
                            TrayStage.COVER -> LiveLine("The cloth comes down.")
                            TrayStage.ASK -> state.round?.let { TrayQuestion(it, state, vm::choose) }
                            TrayStage.OVER -> FinishPanel(finish, vm::retrySave, onExit)
                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}

/** The gold poster carries the score, and during a round the tray itself. */
@Composable
private fun TrayPoster(state: TrayUi) {
    Poster(ink = Lg.colors.mustard, modifier = Modifier.fillMaxWidth(), pattern = PosterPattern.DOTS) {
        val on = LocalContentColor.current
        Column(modifier = Modifier.padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.lg, bottom = 44.dp)) {
            val round = state.round
            if (state.stage == TrayStage.INTRO || round == null) {
                Text("Best", style = Lg.type.heading, color = on)
                Text(
                    state.best.toString(),
                    style = Lg.type.poster.copy(fontSize = Lg.type.poster.fontSize * 2, lineHeight = Lg.type.poster.lineHeight * 2),
                    color = on,
                )
                Text("Eight objects to start, one more each round, and less time to look.", style = Lg.type.bodyStrong, color = on)
                return@Column
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Round ${round.number}: ${round.set.title}", style = Lg.type.heading, color = on)
                    Text("Score ${state.score}", style = Lg.type.title, color = on)
                }
                LivesRow(lives = state.lives, max = TrayGame.LIVES, lost = on.copy(alpha = 0.3f))
            }
            Spacer(Modifier.height(Lg.space.md))
            when (state.stage) {
                TrayStage.LOOK -> {
                    TrayGrid(items = round.tray)
                    Spacer(Modifier.height(Lg.space.md))
                    ProgressStrip(progress = state.lookLeft, color = on)
                }
                TrayStage.COVER -> Cloth(rows = (round.tray.size + TRAY_COLUMNS - 1) / TRAY_COLUMNS)
                TrayStage.ASK -> when {
                    state.answered -> TrayGrid(items = round.tray)
                    round.ask == TrayAsk.GONE -> TrayGrid(items = round.after)
                    else -> Cloth(rows = (round.tray.size + TRAY_COLUMNS - 1) / TRAY_COLUMNS)
                }
                else -> TrayGrid(items = round.tray)
            }
        }
    }
}

/** Objects on paper squares, three to a row: the emoji large, the Russian name under it. */
@Composable
private fun TrayGrid(items: List<TrayItem>) {
    Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
        items.chunked(TRAY_COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
                row.forEach { item -> TraySlot(item, Modifier.weight(1f)) }
                repeat(TRAY_COLUMNS - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun TraySlot(item: TrayItem, modifier: Modifier) {
    Column(
        modifier = modifier
            .background(Lg.colors.raised, Lg.shape.small)
            .padding(vertical = Lg.space.sm, horizontal = Lg.space.xs)
            .semantics { contentDescription = "${item.ru}, ${item.en}" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(item.emoji, fontSize = 34.sp, textAlign = TextAlign.Center)
        RussianText(text = item.ru, style = Lg.type.label, color = Lg.colors.ink)
    }
}

/** The cloth over the tray: a flat red field with printed stripes. */
@Composable
private fun Cloth(rows: Int) {
    Poster(
        ink = Lg.colors.red,
        pattern = PosterPattern.STRIPES,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = (rows * 76).dp)
            .semantics { contentDescription = "The tray is covered" },
    ) {}
}

@Composable
private fun TrayIntro() {
    VoronSays(mood = VoronMood.TALKING) {
        Text(
            "Agents train their eyes with this. Look at the tray, then tell me what changed.",
            style = Lg.type.body,
            color = Lg.colors.ink,
        )
    }
}

@Composable
private fun TrayQuestion(round: TrayRound, state: TrayUi, onChoose: (Int) -> Unit) {
    val colors = Lg.colors
    GameHeading(
        when (round.ask) {
            TrayAsk.GONE -> "One object is gone. Which one?"
            TrayAsk.WAS_THERE -> "Which of these was on the tray?"
            TrayAsk.NAME -> "This was on the tray. What is it called?"
        },
    )
    Spacer(Modifier.height(Lg.space.md))
    if (round.ask == TrayAsk.NAME) {
        Text(
            round.target.emoji,
            fontSize = 56.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = round.target.en },
        )
        Spacer(Modifier.height(Lg.space.md))
    }
    Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
        round.options.forEachIndexed { index, item ->
            val look = when {
                !state.answered -> ChoiceState.IDLE
                index == round.answerIndex -> ChoiceState.CORRECT
                index == state.chosen -> ChoiceState.WRONG
                else -> ChoiceState.DIMMED
            }
            val showMeaning = round.ask != TrayAsk.NAME || state.answered
            ChoiceCard(
                text = if (round.ask == TrayAsk.NAME) item.ru else "${item.emoji}  ${item.ru}",
                state = look,
                onClick = { onChoose(index) },
                supporting = if (showMeaning) item.en else null,
                russian = true,
            )
        }
    }
    if (state.answered) {
        Spacer(Modifier.height(Lg.space.md))
        LiveLine(
            text = if (state.right) "Right." else "It was ${round.target.ru}, ${round.target.en}.",
            color = verdictColor(state.right, colors),
        )
    }
}

@Composable
private fun TrayBottom(state: TrayUi, vm: TrayViewModel) {
    when (state.stage) {
        TrayStage.INTRO -> PinnedBar { PressButton(text = "Lay the tray", onClick = vm::start, icon = LgIcon.TRAY) }
        TrayStage.LOOK -> PinnedBar { PressButton(text = "Cover it now", onClick = vm::ready, tone = Tone.PLAIN) }
        TrayStage.ASK -> if (state.answered) {
            PinnedBar {
                PressButton(
                    text = if (state.lives <= 0) "See the result" else "Next round",
                    onClick = vm::next,
                    tone = Tone.PRIMARY,
                )
            }
        }
        TrayStage.OVER -> if (state.newBest) {
            PinnedBar { StampMark(text = "New best", modifier = Modifier.align(Alignment.CenterHorizontally)) }
        }
        else -> Unit
    }
}
