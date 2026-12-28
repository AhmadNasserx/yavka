package app.legenda.feature.games

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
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
import app.legenda.core.audio.TtsStatus
import app.legenda.core.design.ChoiceCard
import app.legenda.core.design.ChoiceState
import app.legenda.core.design.CursiveText
import app.legenda.core.design.DebriefContent
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.Panel
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PosterSheet
import app.legenda.core.design.PressButton
import app.legenda.core.design.ProgressStrip
import app.legenda.core.design.QuietButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.Screen
import app.legenda.core.design.SpeakerButton
import app.legenda.core.design.VoronMood
import app.legenda.core.design.VoronSays
import app.legenda.core.engine.model.Letter
import app.legenda.feature.games.logic.CipherAsk
import app.legenda.feature.games.logic.CipherQuestion
import app.legenda.feature.games.logic.FinishState

/** One letter group: the strategy, a card per letter, quick tests, then real words to decode. */
@Composable
fun CipherScreen(groupId: String, onExit: () -> Unit) {
    val application = LocalContext.current.applicationContext as Application
    val vm: CipherViewModel = viewModel(key = "cipher:$groupId", factory = CipherViewModel.factory(groupId, application))
    val state by vm.ui.collectAsStateWithLifecycle()
    val finish by vm.finish.collectAsStateWithLifecycle()
    val reward = (finish as? FinishState.Done)?.reward
    val result = state.result

    BackHandler(onBack = onExit)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.resume() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { vm.pause() }

    if (state.stage == CipherStage.DONE && result != null && reward != null) {
        DebriefContent(result = result, reward = reward, onContinue = onExit, onStamp = vm::stamp, onTick = vm::tick)
        return
    }

    Screen(
        title = state.group?.title ?: "Cipher",
        onBack = onExit,
        bottomBar = { CipherBottom(state, vm) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            val group = state.group
            when {
                state.stage == CipherStage.LOADING -> CalmPanel(title = "Opening the cipher", body = "Loading the letters.")
                state.stage == CipherStage.FAILED || group == null -> CalmPanel(
                    title = "These letters did not load",
                    body = "Check the course files and try again.",
                    primary = "Try again",
                    onPrimary = vm::reload,
                    secondary = "Back",
                    onSecondary = onExit,
                )
                state.stage == CipherStage.INTRO -> {
                    IntroPoster(group.letters)
                    PosterSheet(overlap = 20.dp, padding = PaddingValues(Lg.space.gutter)) {
                        VoronSays(mood = VoronMood.TALKING) {
                            Text(group.strategy, style = Lg.type.body, color = Lg.colors.ink)
                        }
                    }
                }
                state.stage == CipherStage.CARDS -> group.letters.getOrNull(state.card)?.let { letter ->
                    LetterCard(letter, state, onSay = vm::say)
                }
                state.stage == CipherStage.QUIZ -> state.question?.let { question ->
                    QuizBody(question, state, onSay = vm::say, onChoose = vm::choose)
                }
                else -> FinishPanel(finish, vm::retrySave, onExit)
            }
        }
    }
}

@Composable
private fun IntroPoster(letters: List<Letter>) {
    Poster(ink = Lg.colors.ink, modifier = Modifier.fillMaxWidth(), pattern = PosterPattern.RAYS) {
        val on = LocalContentColor.current
        Column(modifier = Modifier.padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.lg, bottom = 44.dp)) {
            Text("${letters.size} letters", style = Lg.type.heading, color = on)
            Spacer(Modifier.height(Lg.space.sm))
            RussianText(
                text = letters.joinToString("  ") { it.upper },
                style = Lg.type.poster.copy(fontFamily = Lg.type.russianHero.fontFamily),
                color = Lg.colors.mustard,
            )
        }
    }
}

/** One letter on a black poster: both forms large, the handwritten form in gold, then sound and words on paper. */
@Composable
private fun LetterCard(letter: Letter, state: CipherUi, onSay: (String) -> Unit) {
    val group = state.group ?: return
    Poster(ink = Lg.colors.ink, modifier = Modifier.fillMaxWidth(), pattern = PosterPattern.RAYS, rayCentre = androidx.compose.ui.geometry.Offset(0.3f, 0.5f)) {
        val on = LocalContentColor.current
        Column(modifier = Modifier.padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.lg, bottom = 44.dp)) {
            Text("Letter ${state.card + 1} of ${group.letters.size}", style = Lg.type.label, color = on)
            Spacer(Modifier.height(Lg.space.xs))
            ProgressStrip(progress = (state.card + 1f) / group.letters.size, color = Lg.colors.mustard)
            Spacer(Modifier.height(Lg.space.md))
            Row(verticalAlignment = Alignment.Bottom) {
                RussianText(
                    text = "${letter.upper} ${letter.lower}",
                    style = Lg.type.poster.copy(
                        fontFamily = Lg.type.russianHero.fontFamily,
                        fontSize = Lg.type.poster.fontSize * 2,
                        lineHeight = Lg.type.poster.lineHeight * 2,
                    ),
                    color = on,
                    modifier = Modifier.weight(1f),
                )
                CursiveText(text = "${letter.upper} ${letter.lower}", color = Lg.colors.mustard)
            }
            Text("Sounds ${letter.sound}", style = Lg.type.heading, color = on)
        }
    }
    PosterSheet(overlap = 20.dp, padding = PaddingValues(Lg.space.gutter)) {
        Text(letter.hint, style = Lg.type.body, color = Lg.colors.ink)
        Spacer(Modifier.height(Lg.space.md))
        Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
            letter.words.forEach { word ->
                Panel(padding = PaddingValues(horizontal = Lg.space.lg, vertical = Lg.space.sm)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            RussianText(text = word.ru)
                            Caption(word.en)
                        }
                        if (state.voice == TtsStatus.READY) {
                            SpeakerButton(onClick = { onSay(word.ru) }, contentDescription = "Play ${word.en}")
                        }
                    }
                }
            }
        }
        if (state.voice != TtsStatus.READY) {
            Spacer(Modifier.height(Lg.space.md))
            VoiceMissingPanel(state.voice)
        }
    }
}

@Composable
private fun QuizBody(question: CipherQuestion, state: CipherUi, onSay: (String) -> Unit, onChoose: (Int) -> Unit) {
    val colors = Lg.colors
    Column(modifier = Modifier.gutter().padding(top = Lg.space.md)) {
        Caption("Question ${state.cursor + 1} of ${state.queue.size}")
        Spacer(Modifier.height(Lg.space.xs))
        ProgressStrip(progress = (state.cursor + 1f) / state.queue.size.coerceAtLeast(1))
        Spacer(Modifier.height(Lg.space.lg))
        Text(
            when (question.ask) {
                CipherAsk.SOUND_TO_LETTER -> "Which letter makes this sound?"
                CipherAsk.LETTER_TO_SOUND -> "How do you read this letter?"
                CipherAsk.TELL_APART -> "These look alike. Which one makes this sound?"
                CipherAsk.DECODE -> "Read the word. What does it mean?"
            },
            style = Lg.type.label,
            color = colors.inkMuted,
        )
        Spacer(Modifier.height(Lg.space.md))
        if (question.ask == CipherAsk.LETTER_TO_SOUND || question.ask == CipherAsk.DECODE) {
            RussianText(text = question.prompt, style = Lg.type.russianHero)
        } else {
            Text(question.prompt.replaceFirstChar { it.uppercase() }, style = Lg.type.heading, color = colors.ink)
        }
        Spacer(Modifier.height(Lg.space.md))
        val canPlay = question.speak.isNotBlank() && state.voice == TtsStatus.READY &&
            (question.ask != CipherAsk.DECODE || state.answered)
        if (canPlay) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SpeakerButton(onClick = { onSay(question.speak) }, playing = state.playing, contentDescription = "Play an example")
                Spacer(Modifier.width(Lg.space.md))
                Caption(if (question.ask == CipherAsk.DECODE) "Hear it" else "Hear a word with this sound")
            }
            Spacer(Modifier.height(Lg.space.md))
        }
        Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
            question.options.forEachIndexed { index, option ->
                val look = when {
                    !state.answered -> ChoiceState.IDLE
                    index == question.answer -> ChoiceState.CORRECT
                    index == state.chosen -> ChoiceState.WRONG
                    else -> ChoiceState.DIMMED
                }
                ChoiceCard(text = option, state = look, onClick = { onChoose(index) }, russian = question.russianOptions)
            }
        }
        if (state.answered) {
            val right = state.chosen == question.answer
            Spacer(Modifier.height(Lg.space.md))
            LiveLine(
                text = if (right) "Right." else "It is ${question.options[question.answer]}.",
                color = verdictColor(right, colors),
            )
        }
    }
}

@Composable
private fun CipherBottom(state: CipherUi, vm: CipherViewModel) {
    when (state.stage) {
        CipherStage.INTRO -> PinnedBar { PressButton(text = "Meet the letters", onClick = vm::begin, icon = LgIcon.CIPHER) }
        CipherStage.CARDS -> PinnedBar {
            PressButton(text = if (state.lastCard) "Test me" else "Next letter", onClick = vm::nextCard)
            if (state.card > 0) QuietButton(text = "Previous letter", onClick = vm::previousCard)
        }
        CipherStage.QUIZ -> if (state.answered) {
            PinnedBar {
                PressButton(
                    text = if (state.cursor + 1 >= state.queue.size) "Finish" else "Next",
                    onClick = vm::nextQuestion,
                )
            }
        }
        else -> Unit
    }
}
