package app.legenda.feature.session

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.audio.TtsStatus
import app.legenda.core.design.ChoiceCard
import app.legenda.core.design.ChoiceState
import app.legenda.core.design.CursiveText
import app.legenda.core.design.CyrillicKeyboard
import app.legenda.core.design.DebriefContent
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.Panel
import app.legenda.core.design.PressButton
import app.legenda.core.design.ProgressStrip
import app.legenda.core.design.QuietButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.SpeakerButton
import app.legenda.core.design.Tile
import app.legenda.core.design.Tone
import app.legenda.core.design.VerdictSheet
import app.legenda.core.design.Waveform
import app.legenda.core.engine.model.Word
import app.legenda.core.engine.nav.Navigate
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.Exercise
import app.legenda.feature.session.logic.Outcome
import kotlinx.coroutines.delay

private const val DRILL_TICK_MS = 100L

/**
 * The session player: a top bar with close, progress and combo, one exercise filling the screen with its
 * answer area at thumb height, and the verdict sheet sliding up after each answer.
 */
@Composable
fun SessionScreen(route: Route.Session, navigate: Navigate, onExit: () -> Unit) {
    val application = LocalContext.current.applicationContext as Application
    val vm: SessionViewModel = viewModel(key = "session:$route", factory = SessionViewModel.factory(route, application))
    val state by vm.ui.collectAsStateWithLifecycle()
    val leave: () -> Unit = { vm.askLeave(onExit) }

    BackHandler(onBack = if (state.stage == SessionStage.DONE) onExit else leave)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.resume() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { vm.pause() }

    val result = state.result
    val reward = state.reward
    if (state.stage == SessionStage.DONE && result != null && reward != null) {
        DebriefContent(
            result = result,
            reward = reward,
            onContinue = onExit,
            onStamp = vm::stamp,
            onTick = vm::tick,
            labelTitle = state.labelTitle,
        )
        return
    }

    if (state.confirmLeave) {
        AlertDialog(
            onDismissRequest = vm::stayInSession,
            containerColor = Lg.colors.surface,
            title = { Text("Leave this session?", style = Lg.type.heading, color = Lg.colors.ink) },
            text = { Text("Your answers so far will not count.", style = Lg.type.body, color = Lg.colors.ink) },
            confirmButton = { QuietButton(text = "Leave", onClick = onExit) },
            dismissButton = { QuietButton(text = "Keep going", onClick = vm::stayInSession) },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Lg.colors.wall)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        TopBar(state, onClose = leave)
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (state.stage) {
                SessionStage.LOADING -> Calm("Getting your exercises ready.")
                SessionStage.SAVING -> Calm("Saving this session.")
                SessionStage.EMPTY -> Calm("Nothing to practise here yet. Finish a lesson first, then come back.", "Back", onExit)
                SessionStage.FAILED -> Calm("This session did not load. Check the course files and try again.", "Try again", vm::load)
                SessionStage.SAVE_FAILED -> Calm("This session did not save. Try again.", "Try again", vm::retrySave)
                SessionStage.RUN -> state.exercise?.let { exercise -> ExerciseArea(exercise, state, vm) }
                SessionStage.DONE -> Unit
            }
            val verdict = state.verdict
            VerdictSheet(
                visible = verdict != null,
                correct = verdict?.outcome == Outcome.RIGHT || verdict?.outcome == Outcome.CLOSE,
                title = verdict?.title.orEmpty(),
                detail = verdict?.detail,
                onContinue = vm::next,
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                val play: String? = verdict?.play
                if (play != null && state.voice == TtsStatus.READY) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SpeakerButton(onClick = { vm.play(play) }, playing = state.playing)
                        Spacer(Modifier.width(Lg.space.sm))
                        QuietButton(text = "Slow", onClick = { vm.play(play, slow = true) }, icon = LgIcon.SLOW)
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBar(state: SessionUi, onClose: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Lg.space.sm, vertical = Lg.space.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            QuietButton(text = "Close", onClick = onClose, icon = LgIcon.CLOSE)
            ProgressStrip(progress = state.progress, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(Lg.space.md))
            Text(
                text = if (state.combo > 1) "×${state.combo}" else "",
                style = Lg.type.bodyStrong,
                color = Lg.colors.ink,
                modifier = Modifier.width(40.dp),
                textAlign = TextAlign.End,
            )
        }
        val milestone = state.comboShown
        if (milestone != null && milestone == state.combo) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(top = Lg.space.xs)
                    .background(Lg.colors.mustard, Lg.shape.small)
                    .padding(horizontal = Lg.space.md, vertical = Lg.space.xs),
            ) {
                Text("$milestone in a row", style = Lg.type.label, color = Lg.colors.onMustard)
            }
        }
    }
}

@Composable
private fun Calm(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Column(Modifier.fillMaxSize().padding(Lg.space.gutter), verticalArrangement = Arrangement.Center) {
        Panel {
            Text(text, style = Lg.type.body, color = Lg.colors.ink)
            if (action != null) {
                Spacer(Modifier.height(Lg.space.md))
                PressButton(text = action, onClick = onAction)
            }
        }
    }
}

/** The prompt sits on top, the answer area below it at thumb height. */
@Composable
private fun ExerciseArea(exercise: Exercise, state: SessionUi, vm: SessionViewModel) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Lg.space.gutter, vertical = Lg.space.md),
    ) {
        when (exercise) {
            is Exercise.Teach -> TeachCard(exercise, state, vm)
            is Exercise.PickMeaning -> ChoiceExercise("What does it mean?", state, vm, exercise.choices, exercise.answer, russianChoices = false) {
                HeroWord(exercise.word.ru, state, vm)
            }
            is Exercise.PickRussian -> ChoiceExercise("Pick the Russian", state, vm, exercise.choices, exercise.answer, russianChoices = true) {
                Text(exercise.word.en, style = Lg.type.title, color = Lg.colors.ink)
            }
            is Exercise.ListenPick -> ChoiceExercise("Listen and pick the word", state, vm, exercise.choices, exercise.answer, russianChoices = true) {
                ListenOnly(exercise.word.ru, state, vm)
            }
            is Exercise.Cloze -> ChoiceExercise("Fill the gap", state, vm, exercise.choices, exercise.answer, russianChoices = true) {
                Text(exercise.sentence.en, style = Lg.type.body, color = Lg.colors.inkMuted)
                Spacer(Modifier.height(Lg.space.sm))
                RussianText(text = "${exercise.before} ____ ${exercise.after}".trim())
            }
            is Exercise.DrillCard -> DrillExercise(exercise, state, vm)
            is Exercise.TypeWord -> TypeExercise(exercise, state, vm)
            is Exercise.Build -> BuildExercise(exercise, state, vm)
            is Exercise.Match -> MatchExercise(exercise, state, vm)
            is Exercise.Speak -> SpeakExercise(exercise, state, vm)
        }
        // Room for the verdict sheet, so it never covers the answer that was given.
        Spacer(Modifier.height(if (state.verdict != null) 200.dp else Lg.space.lg))
    }
}

@Composable
private fun Instruction(text: String) {
    Text(text, style = Lg.type.label, color = Lg.colors.inkMuted)
    Spacer(Modifier.height(Lg.space.md))
}

/** A Russian word in the hero size with play and slow buttons beside it. */
@Composable
private fun HeroWord(ru: String, state: SessionUi, vm: SessionViewModel) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        RussianText(text = ru, style = Lg.type.russianHero, modifier = Modifier.weight(1f))
        PlayPair(ru, state, vm)
    }
}

@Composable
private fun PlayPair(ru: String, state: SessionUi, vm: SessionViewModel, large: Boolean = false) {
    if (state.voice != TtsStatus.READY) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        SpeakerButton(onClick = { vm.play(ru) }, playing = state.playing, large = large)
        Spacer(Modifier.width(Lg.space.xs))
        QuietButton(text = "Slow", onClick = { vm.play(ru, slow = true) }, icon = LgIcon.SLOW)
    }
}

@Composable
private fun ListenOnly(ru: String, state: SessionUi, vm: SessionViewModel) {
    if (state.voice == TtsStatus.READY) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { PlayPair(ru, state, vm, large = true) }
    } else {
        RussianText(text = ru, style = Lg.type.russianHero)
        Text("No Russian voice on this device, so the word is shown instead.", style = Lg.type.small, color = Lg.colors.inkMuted)
    }
}

@Composable
private fun TeachCard(exercise: Exercise.Teach, state: SessionUi, vm: SessionViewModel) {
    var cursive by remember(state.turn) { mutableStateOf(false) }
    val word = exercise.word
    Instruction("New word")
    Panel {
        if (cursive) CursiveText(text = word.ru) else RussianText(text = word.ru, style = Lg.type.russianHero)
        Text(word.en, style = Lg.type.title, color = Lg.colors.ink)
        Spacer(Modifier.height(Lg.space.sm))
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlayPair(word.ru, state, vm)
            Spacer(Modifier.weight(1f))
            QuietButton(text = if (cursive) "Print" else "Cursive", onClick = { cursive = !cursive })
        }
        word.hint?.let { hint ->
            Spacer(Modifier.height(Lg.space.sm))
            Text(hint, style = Lg.type.body, color = Lg.colors.ink)
        }
        exercise.example?.let { example ->
            Spacer(Modifier.height(Lg.space.md))
            RussianText(text = example.ru)
            Text(example.en, style = Lg.type.small, color = Lg.colors.inkMuted)
        }
    }
    Spacer(Modifier.height(Lg.space.xl))
    PressButton(text = "Got it", onClick = vm::gotIt)
}

@Composable
private fun ChoiceExercise(
    instruction: String,
    state: SessionUi,
    vm: SessionViewModel,
    choices: List<String>,
    answer: Int,
    russianChoices: Boolean,
    prompt: @Composable () -> Unit,
) {
    Instruction(instruction)
    prompt()
    Spacer(Modifier.height(Lg.space.xxl))
    Choices(choices, answer, state, russianChoices, vm::choose)
}

@Composable
private fun Choices(choices: List<String>, answer: Int, state: SessionUi, russian: Boolean, onChoose: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
        choices.forEachIndexed { index, choice ->
            val look = when {
                state.verdict == null -> ChoiceState.IDLE
                index == answer -> ChoiceState.CORRECT
                index == state.chosen -> ChoiceState.WRONG
                else -> ChoiceState.DIMMED
            }
            ChoiceCard(text = choice, state = look, onClick = { onChoose(index) }, russian = russian)
        }
    }
}

/** A drill card: the instruction stays visible, the time strip shrinks, the cue is big. No limit with TalkBack on. */
@Composable
private fun DrillExercise(exercise: Exercise.DrillCard, state: SessionUi, vm: SessionViewModel) {
    val context = LocalContext.current
    val timed = remember {
        val manager = context.getSystemService(AccessibilityManager::class.java)
        manager?.isTouchExplorationEnabled != true
    }
    var left by remember(state.turn) { mutableFloatStateOf(1f) }
    LaunchedEffect(state.turn, timed) {
        if (!timed) return@LaunchedEffect
        val steps = (exercise.limitMs / DRILL_TICK_MS).toInt().coerceAtLeast(1)
        for (i in 1..steps) {
            delay(DRILL_TICK_MS)
            if (vm.ui.value.verdict != null) return@LaunchedEffect
            left = 1f - i.toFloat() / steps
        }
        vm.timedOut()
    }
    Instruction(exercise.instruction)
    if (timed) {
        ProgressStrip(progress = left, color = Lg.colors.mustard)
        Spacer(Modifier.height(Lg.space.md))
    }
    Text("Like this: ${exercise.model.cue} → ${exercise.model.answer}", style = Lg.type.small, color = Lg.colors.inkMuted)
    Spacer(Modifier.height(Lg.space.md))
    RussianText(text = exercise.cue, style = Lg.type.russianHero)
    Spacer(Modifier.height(Lg.space.xl))
    Choices(exercise.choices, exercise.answer, state, russian = true, onChoose = vm::choose)
}

@Composable
private fun TypeExercise(exercise: Exercise.TypeWord, state: SessionUi, vm: SessionViewModel) {
    Instruction("Type it in Russian")
    Text(exercise.word.en, style = Lg.type.title, color = Lg.colors.ink)
    Spacer(Modifier.height(Lg.space.lg))
    Panel {
        RussianText(text = state.typed.ifEmpty { " " }, style = Lg.type.russianHero, showStress = false)
    }
    Spacer(Modifier.height(Lg.space.md))
    if (state.verdict == null) {
        CyrillicKeyboard(onKey = vm::type, onBackspace = vm::backspace, onSpace = { vm.type(' ') })
        Spacer(Modifier.height(Lg.space.sm))
        PressButton(text = "Check", onClick = vm::check, enabled = state.typed.isNotBlank(), icon = LgIcon.CHECK)
    }
}

/** Tiles move up to the answer line; tapping a placed tile sends it back. Dictation hides the sentence. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BuildExercise(exercise: Exercise.Build, state: SessionUi, vm: SessionViewModel) {
    if (exercise.audioOnly) {
        Instruction("Write what you hear")
        ListenOnly(exercise.sentence.ru, state, vm)
    } else {
        Instruction("Build the sentence")
        Text(exercise.sentence.en, style = Lg.type.title, color = Lg.colors.ink)
    }
    Spacer(Modifier.height(Lg.space.lg))
    Panel {
        FlowRow(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            horizontalArrangement = Arrangement.spacedBy(Lg.space.sm),
            verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
        ) {
            state.built.forEachIndexed { position, tile ->
                Tile(text = exercise.tiles[tile], onClick = { vm.unplace(position) })
            }
        }
    }
    Spacer(Modifier.height(Lg.space.lg))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Lg.space.sm),
        verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
    ) {
        exercise.tiles.forEachIndexed { index, tile ->
            Tile(
                text = tile,
                onClick = { vm.place(index) },
                state = if (index in state.built) ChoiceState.DIMMED else ChoiceState.IDLE,
            )
        }
    }
    if (state.verdict == null) {
        Spacer(Modifier.height(Lg.space.xl))
        PressButton(text = "Check", onClick = vm::check, enabled = state.built.isNotEmpty(), icon = LgIcon.CHECK)
    }
}

/** Russian on the left, English on the right. A wrong pair turns red and is counted; found pairs turn green. */
@Composable
private fun MatchExercise(exercise: Exercise.Match, state: SessionUi, vm: SessionViewModel) {
    val left = remember(state.turn) { exercise.pairs.shuffled() }
    val right = remember(state.turn) { exercise.pairs.shuffled() }
    var picked by remember(state.turn) { mutableStateOf<Word?>(null) }
    var found by remember(state.turn) { mutableStateOf(setOf<String>()) }
    var wrong by remember(state.turn) { mutableStateOf<String?>(null) }
    var mistakes by remember(state.turn) { mutableIntStateOf(0) }
    Instruction("Match the pairs")
    Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
            left.forEach { word ->
                ChoiceCard(
                    text = word.ru,
                    russian = true,
                    state = when {
                        word.id in found -> ChoiceState.CORRECT
                        picked?.id == word.id -> ChoiceState.SELECTED
                        else -> ChoiceState.IDLE
                    },
                    onClick = { if (word.id !in found) picked = word },
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
            right.forEach { word ->
                ChoiceCard(
                    text = word.en,
                    state = when {
                        word.id in found -> ChoiceState.CORRECT
                        wrong == word.id -> ChoiceState.WRONG
                        else -> ChoiceState.IDLE
                    },
                    onClick = {
                        val chosen = picked
                        if (chosen != null && word.id !in found) {
                            if (chosen.id == word.id) {
                                found = found + word.id
                                wrong = null
                                picked = null
                                if (found.size == exercise.pairs.size) vm.matched(mistakes)
                            } else {
                                mistakes++
                                wrong = word.id
                            }
                        }
                    },
                )
            }
        }
    }
}

/** Listen, then tap to talk. Heard words turn green, missed ones red. Without recognition the learner rates by ear. */
@Composable
private fun SpeakExercise(exercise: Exercise.Speak, state: SessionUi, vm: SessionViewModel) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.speak()
    }
    Instruction("Listen, then say it")
    RussianText(text = exercise.sentence.ru, style = Lg.type.russian)
    Text(exercise.sentence.en, style = Lg.type.small, color = Lg.colors.inkMuted)
    Spacer(Modifier.height(Lg.space.sm))
    PlayPair(exercise.sentence.ru, state, vm)
    Spacer(Modifier.height(Lg.space.lg))
    state.score?.let { score ->
        Text(
            score.words.joinToString(" ") { if (it.hit) it.word else "[${it.word}]" },
            style = Lg.type.bodyStrong,
            color = Lg.colors.ink,
        )
        Text("${score.percent} percent heard. Words in brackets were missed.", style = Lg.type.small, color = Lg.colors.inkMuted)
        Spacer(Modifier.height(Lg.space.md))
    }
    if (state.verdict != null) return
    if (state.canRecognize) {
        Waveform(level = state.level, active = state.listening, modifier = Modifier.fillMaxWidth().height(48.dp))
        Spacer(Modifier.height(Lg.space.md))
        PressButton(
            text = if (state.listening) "Listening" else "Tap and speak",
            icon = LgIcon.MIC,
            enabled = !state.listening,
            onClick = {
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
                if (granted) vm.speak() else launcher.launch(Manifest.permission.RECORD_AUDIO)
            },
        )
    } else {
        Text("This device cannot check speech. Say it aloud, compare by ear, then say how it went.", style = Lg.type.body, color = Lg.colors.ink)
        Spacer(Modifier.height(Lg.space.md))
        PressButton(text = "I said it", onClick = { vm.selfRate(true) })
        Spacer(Modifier.height(Lg.space.sm))
        PressButton(text = "Not yet", onClick = { vm.selfRate(false) }, tone = Tone.PLAIN)
    }
    QuietButton(text = "Can't talk now", onClick = vm::skipSpeaking)
}
