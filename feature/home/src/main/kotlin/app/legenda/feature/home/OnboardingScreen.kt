package app.legenda.feature.home

import android.Manifest
import android.app.Application
import android.content.ActivityNotFoundException
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.legenda.core.audio.Audio
import app.legenda.core.audio.TtsStatus
import app.legenda.core.data.AppGraph
import app.legenda.core.data.LegendProfile
import app.legenda.core.design.ChoiceCard
import app.legenda.core.design.ChoiceState
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.Panel
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PressButton
import app.legenda.core.design.ProgressStrip
import app.legenda.core.design.QuietButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.Tile
import app.legenda.core.design.Tone
import app.legenda.core.design.VoronMedallion
import app.legenda.core.design.VoronMood
import app.legenda.core.engine.model.LegendPack
import app.legenda.core.engine.model.Pair2
import app.legenda.feature.home.logic.OnboardingPlan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Six quick steps on a red poster with Voron speaking each one. Back always works. */
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val graph = AppGraph.get(application)
    val audio = Audio.get(application)
    val voice by audio.ttsStatus.collectAsState()
    val scope = rememberCoroutineScope()

    var step by rememberSaveable { mutableIntStateOf(0) }
    var level by rememberSaveable { mutableIntStateOf(0) }
    var pace by rememberSaveable { mutableIntStateOf(1) }
    var hour by rememberSaveable { mutableIntStateOf(DEFAULT_HOUR) }
    var remind by rememberSaveable { mutableStateOf(false) }
    var pack by remember { mutableStateOf<LegendPack?>(null) }
    var decode by remember { mutableStateOf<List<Pair2>>(emptyList()) }
    var identity by remember { mutableStateOf<LegendProfile?>(null) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try {
            val legend = graph.course.legend()
            pack = legend
            identity = newIdentity(legend, null)
            decode = graph.course.alphabet().groups.firstOrNull()?.decode.orEmpty().take(DECODE_WORDS)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            Unit
        }
    }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> remind = granted }

    BackHandler(enabled = step > 0) { step-- }

    val finish: () -> Unit = {
        if (!saving) {
            saving = true
            val start = OnboardingPlan.levels[level]
            scope.launch {
                try {
                    graph.settings.update {
                        it.copy(
                            onboarded = true,
                            dailyGoalXp = OnboardingPlan.paces[pace].xp,
                            reminderHour = hour,
                            remindersOn = remind,
                            legend = identity ?: it.legend,
                        )
                    }
                    graph.progress.setStageUnlocked(OnboardingPlan.unlockedStage(start))
                    if (start.cipherDone) graph.course.alphabet().groups.forEach { graph.progress.finishCipher(it.id) }
                    onDone()
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    saving = false
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().background(Lg.colors.wall)) {
        Poster(ink = Lg.colors.red, modifier = Modifier.fillMaxWidth(), pattern = PosterPattern.RAYS) {
            val on = LocalContentColor.current
            Column(
                Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = Lg.space.gutter, vertical = Lg.space.lg),
            ) {
                ProgressStrip(progress = (step + 1f) / OnboardingPlan.STEPS, color = Lg.colors.mustard)
                Spacer(Modifier.height(Lg.space.md))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    VoronMedallion(mood = if (step == 0) VoronMood.TALKING else VoronMood.IDLE, size = 72.dp)
                    Spacer(Modifier.width(Lg.space.lg))
                    Text(voronLine(step), style = Lg.type.heading, color = on, modifier = Modifier.weight(1f))
                }
            }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Lg.space.gutter, vertical = Lg.space.lg),
            verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
        ) {
            when (step) {
                0 -> Text("Legenda teaches Russian the way agents learn a cover: a little every day, out loud, with real situations.", style = Lg.type.body, color = Lg.colors.ink)
                1 -> DecodeStep(decode)
                2 -> identity?.let { profile ->
                    IdentityStep(profile, onShuffle = { identity = pack?.let { newIdentity(it, profile.gender) } }) { gender ->
                        identity = pack?.let { newIdentity(it, gender) }
                    }
                }
                3 -> OnboardingPlan.levels.forEachIndexed { i, option ->
                    ChoiceCard(
                        text = option.label,
                        supporting = option.detail,
                        state = if (i == level) ChoiceState.SELECTED else ChoiceState.IDLE,
                        onClick = { level = i },
                    )
                }
                4 -> OnboardingPlan.paces.forEachIndexed { i, option ->
                    ChoiceCard(
                        text = "${option.minutes} minutes",
                        supporting = option.line,
                        state = if (i == pace) ChoiceState.SELECTED else ChoiceState.IDLE,
                        onClick = { pace = i },
                    )
                }
                else -> {
                    Panel {
                        Text("Reminder at ${OnboardingPlan.hourLabel(hour)}", style = Lg.type.heading, color = Lg.colors.ink)
                        Spacer(Modifier.height(Lg.space.sm))
                        Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
                            Tile(text = "Earlier", onClick = { hour = (hour + 23) % 24 }, modifier = Modifier.weight(1f))
                            Tile(text = "Later", onClick = { hour = (hour + 1) % 24 }, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(Lg.space.sm))
                        if (remind) {
                            Text("Voron will remind you then.", style = Lg.type.bodyStrong, color = Lg.colors.ink)
                        } else {
                            PressButton(
                                text = "Remind me",
                                tone = Tone.PLAIN,
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        remind = true
                                    }
                                },
                            )
                        }
                    }
                    Panel {
                        Text(
                            when (voice) {
                                TtsStatus.READY -> "The Russian voice is ready."
                                TtsStatus.CHECKING -> "Checking the Russian voice."
                                else -> "This device has no Russian voice yet. Install one to hear the course."
                            },
                            style = Lg.type.body,
                            color = Lg.colors.ink,
                        )
                        if (voice == TtsStatus.MISSING_VOICE || voice == TtsStatus.UNAVAILABLE) {
                            QuietButton(text = "Install a Russian voice", onClick = {
                                try {
                                    context.startActivity(audio.installVoiceIntent())
                                } catch (_: ActivityNotFoundException) {
                                    Unit
                                }
                            })
                        }
                    }
                }
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = Lg.space.gutter, vertical = Lg.space.md),
        ) {
            val last = step == OnboardingPlan.STEPS - 1
            PressButton(
                text = when {
                    step == 0 -> "Start"
                    last -> "Done"
                    else -> "Next"
                },
                enabled = !saving && (step != 2 || identity != null),
                onClick = { if (last) finish() else step++ },
            )
            if (step > 0) QuietButton(text = "Back", onClick = { step-- }, icon = LgIcon.BACK)
        }
    }
}

private const val DEFAULT_HOUR = 19
private const val DECODE_WORDS = 3

private fun voronLine(step: Int): String = when (step) {
    0 -> "You have a new name to learn. And a language."
    1 -> "You can already read some of it. Try."
    2 -> "This is who you will be. Shuffle until it fits."
    3 -> "Where are you now?"
    4 -> "How much time a day?"
    else -> "When should I find you?"
}

private fun newIdentity(pack: LegendPack, gender: String?): LegendProfile {
    val names = pack.names.filter { gender == null || it.gender == gender }.ifEmpty { pack.names }
    val name = names.random()
    return LegendProfile(
        first = name.first,
        patronymic = name.patronymic,
        surname = name.surname,
        gender = name.gender,
        townRu = pack.towns.random().ru,
        jobRu = pack.jobs.random().ru,
        slots = emptyMap(),
    )
}

/** Three real words from the first letter group, each with three meanings to pick from and instant feedback. */
@Composable
private fun DecodeStep(words: List<Pair2>) {
    words.forEachIndexed { index, word ->
        var picked by remember(word) { mutableStateOf<String?>(null) }
        val options = remember(word) { (words.map { it.en }.distinct()).shuffled() }
        Panel {
            Text("Word ${index + 1}", style = Lg.type.label, color = Lg.colors.inkMuted)
            RussianText(text = word.ru, style = Lg.type.russianHero)
            Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.xs)) {
                options.forEach { option ->
                    Tile(
                        text = option,
                        onClick = { picked = option },
                        modifier = Modifier.weight(1f),
                        state = when {
                            picked == null -> ChoiceState.IDLE
                            option == word.en -> ChoiceState.CORRECT
                            option == picked -> ChoiceState.WRONG
                            else -> ChoiceState.DIMMED
                        },
                    )
                }
            }
            if (picked != null) {
                Text(
                    if (picked == word.en) "Right. You read Russian." else "It means ${word.en}.",
                    style = Lg.type.bodyStrong,
                    color = if (picked == word.en) Lg.colors.goodEdge else Lg.colors.redEdge,
                )
            }
        }
    }
}

/** The ID card: name, patronymic and surname big, town and job under them, a shuffle and a gender switch. */
@Composable
private fun IdentityStep(profile: LegendProfile, onShuffle: () -> Unit, onGender: (String) -> Unit) {
    Panel {
        Text("Identity card", style = Lg.type.label, color = Lg.colors.inkMuted)
        RussianText(text = profile.first, style = Lg.type.russianHero)
        RussianText(text = "${profile.patronymic} ${profile.surname}", style = Lg.type.russian)
        Spacer(Modifier.height(Lg.space.sm))
        RussianText(text = "${profile.jobRu}, ${profile.townRu}", style = Lg.type.bodyStrong, color = Lg.colors.inkMuted)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
        Tile(text = "Man", onClick = { onGender("m") }, modifier = Modifier.weight(1f), state = if (profile.gender == "m") ChoiceState.SELECTED else ChoiceState.IDLE)
        Tile(text = "Woman", onClick = { onGender("f") }, modifier = Modifier.weight(1f), state = if (profile.gender == "f") ChoiceState.SELECTED else ChoiceState.IDLE)
    }
    Box(Modifier.fillMaxWidth()) {
        PressButton(text = "Shuffle", onClick = onShuffle, tone = Tone.PLAIN)
    }
}
