package app.legenda.feature.session

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.Panel
import app.legenda.core.design.PressButton
import app.legenda.core.design.PronunciationText
import app.legenda.core.design.QuietButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.Waveform
import app.legenda.core.engine.model.Sentence
import app.legenda.core.engine.session.Exercise
import app.legenda.core.engine.text.Ru
import app.legenda.core.engine.text.SpeechScore

/**
 * Listen, then talk. The microphone is asked for here, with a reason, the first time the learner talks.
 * Hits and misses are coloured and underlined, so colour is never the only signal.
 */
@Composable
internal fun SpeakItem(
    item: Exercise.Speak,
    ui: SessionUi,
    onListen: () -> Unit,
    onStop: () -> Unit,
    onMicDenied: () -> Unit,
    onCantTalk: () -> Unit,
    onRate: () -> Unit,
    onPlay: (String, Boolean) -> Unit,
) {
    val context = LocalContext.current
    var asking by rememberSaveable { mutableStateOf(false) }
    val answered = ui.outcome != null
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        asking = false
        if (granted) onListen() else onMicDenied()
    }
    fun talk() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) onListen() else asking = true
    }

    ItemFrame(
        instruction = "Say it aloud.",
        prompt = {
            EnglishPrompt(item.sentence.en)
            SentenceLine(item.sentence, ui.heard)
            PronunciationText(ru = item.sentence.ru, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            PlayRow(item.sentence.ru, onPlay)
        },
        answer = {
            Column(verticalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
                when {
                    answered -> Unit
                    ui.listening -> {
                        Waveform(level = ui.level, modifier = Modifier.fillMaxWidth().height(48.dp))
                        Text("Listening. Tap stop when you are done.", style = Lg.type.body, color = Lg.colors.ink)
                        QuietButton(text = "Stop", onClick = onStop, icon = LgIcon.MIC)
                    }
                    ui.speakFallback -> {
                        Text(
                            "Speech check is not available here. Listen, say the line aloud, then rate yourself.",
                            style = Lg.type.body,
                            color = Lg.colors.ink,
                        )
                        PressButton(text = "I said it right", onClick = onRate)
                        QuietButton(text = "Not yet", onClick = onRate)
                    }
                    asking -> MicrophoneAsk(
                        onAllow = { launcher.launch(Manifest.permission.RECORD_AUDIO) },
                        onNotNow = {
                            asking = false
                            onMicDenied()
                        },
                    )
                    ui.speakRetry -> {
                        Text("One more try.", style = Lg.type.body, color = Lg.colors.ink)
                        PressButton(text = "Try once more", onClick = ::talk, icon = LgIcon.MIC)
                    }
                    ui.noSpeech -> {
                        Text("Nothing heard. Try again when you are ready.", style = Lg.type.body, color = Lg.colors.ink)
                        PressButton(text = "Tap to talk", onClick = ::talk, icon = LgIcon.MIC)
                    }
                    else -> PressButton(text = "Tap to talk", onClick = ::talk, icon = LgIcon.MIC)
                }
                if (!answered && !ui.listening && !ui.speakFallback && !asking) {
                    QuietButton(text = "Can't talk now", onClick = onCantTalk)
                }
            }
        },
    )
}

private const val SENTENCE_SP = 34
private const val SENTENCE_MIN_SP = 22

@Composable
private fun MicrophoneAsk(onAllow: () -> Unit, onNotNow: () -> Unit) {
    Panel {
        Text(
            "Yavka uses the microphone only while you talk, to check your Russian.",
            style = Lg.type.body,
            color = Lg.colors.ink,
        )
        PressButton(text = "Allow microphone", onClick = onAllow, icon = LgIcon.MIC)
        QuietButton(text = "Not now", onClick = onNotNow)
    }
}

/** The sentence, with each word coloured by whether it was heard and underlined either way. */
@Composable
private fun SentenceLine(sentence: Sentence, heard: SpeechScore?) {
    val colors = Lg.colors
    val tokens = Ru.tokens(sentence.ru)
    if (heard == null || heard.words.size != tokens.size) {
        FitText(showRu(sentence.ru), Lg.type.russianHero, colors.ink, maxSp = SENTENCE_SP, minSp = SENTENCE_MIN_SP, maxLines = 2)
        return
    }
    val shown = tokens.map { showRu(it) }
    val hits = heard.words.count { it.hit }
    val line = buildAnnotatedString {
        shown.forEachIndexed { index, word ->
            if (index > 0) append(" ")
            val hit = heard.words[index].hit
            withStyle(
                SpanStyle(
                    color = if (hit) colors.good else colors.red,
                    fontWeight = if (hit) FontWeight.Normal else FontWeight.Bold,
                    textDecoration = TextDecoration.Underline,
                ),
            ) {
                append(word)
            }
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Lg.space.xs)) {
        FitText(line, Lg.type.russianHero, colors.ink, maxSp = SENTENCE_SP, minSp = SENTENCE_MIN_SP, maxLines = 2)
        Text("$hits of ${tokens.size} words heard.", style = Lg.type.small, color = colors.inkMuted)
    }
}
