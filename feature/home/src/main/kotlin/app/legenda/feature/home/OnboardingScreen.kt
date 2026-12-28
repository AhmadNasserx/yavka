package app.legenda.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.legenda.core.data.AppGraph
import app.legenda.core.data.LegendProfile
import app.legenda.core.design.LocalShowStress
import app.legenda.core.design.PressButton
import app.legenda.core.design.Screen
import app.legenda.feature.home.logic.DecodeQuiz
import app.legenda.feature.home.logic.IdentityDeal
import app.legenda.feature.home.logic.Pace
import app.legenda.feature.home.logic.Placement

/** Where the reminder stands: not asked yet, granted, or refused. */
enum class ReminderChoice { UNASKED, ON, OFF }

private const val DEFAULT_HOUR = 19

private val STEP_LINES = listOf(
    "You have a new name to learn. And a language.",
    "Three words you can already read. Tell me what they say.",
    "Choose the cover you will answer to. Shuffle until one fits.",
    "Where are you now? Pick the honest answer. Nobody grades this.",
    "How much time each day? Small and steady is the plan that lasts.",
    "When shall I knock, and can you hear me?",
)

/**
 * Six steps. Every answer is kept while the learner moves back and forth, and through a rotation.
 * Nothing is written until the last step.
 */
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val model: OnboardingViewModel = viewModel { OnboardingViewModel(AppGraph.get(context)) }
    val loaded by model.state.collectAsStateWithLifecycle()
    val saving by model.saving.collectAsStateWithLifecycle()
    val saveError by model.saveError.collectAsStateWithLifecycle()

    var step by rememberSaveable { mutableIntStateOf(0) }
    var placementIndex by rememberSaveable { mutableIntStateOf(-1) }
    var paceIndex by rememberSaveable { mutableIntStateOf(Pace.DEFAULT.ordinal) }
    var gender by rememberSaveable { mutableStateOf("m") }
    var nameIndex by rememberSaveable { mutableIntStateOf(-1) }
    var townIndex by rememberSaveable { mutableIntStateOf(0) }
    var jobIndex by rememberSaveable { mutableIntStateOf(0) }
    var hour by rememberSaveable { mutableIntStateOf(DEFAULT_HOUR) }
    var reminder by rememberSaveable { mutableStateOf(ReminderChoice.UNASKED) }

    val deal = if (nameIndex >= 0) IdentityDeal(nameIndex, townIndex, jobIndex) else null
    val requestReminder = rememberReminderPermission { granted ->
        reminder = if (granted) ReminderChoice.ON else ReminderChoice.OFF
    }

    Screen(title = null, onBack = null) { padding ->
        CompositionLocalProvider(LocalShowStress provides true) {
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                when (val ready = loaded) {
                    Load.Loading -> LoadingPlaceholder(modifier = Modifier.fillMaxSize())
                    is Load.Failed -> FailedNote(message = ready.message, onRetry = model::retry)
                    is Load.Ready -> {
                        val reference = ready.value
                        val pack = reference.legend
                        val placement = Placement.entries.getOrNull(placementIndex)
                        val pace = Pace.entries[paceIndex]
                        val back: () -> Unit = { step = (step - 1).coerceAtLeast(0) }
                        val next: () -> Unit = { step = (step + 1).coerceAtMost(ONBOARDING_STEPS - 1) }
                        if (step == 0) {
                            IntroPoster(line = STEP_LINES[0], onStart = next)
                        } else {
                            when (step) {
                                1 -> OnboardingFrame(step = step, line = STEP_LINES[step], onBack = back) {
                                    DecodeStep(
                                        questions = DecodeQuiz.questions(reference.decode),
                                        onDone = next,
                                    )
                                }
                                2 -> OnboardingFrame(
                                    step = step,
                                    line = STEP_LINES[step],
                                    onBack = back,
                                    primary = { PressButton(text = "This cover", onClick = next) },
                                ) {
                                    IdentityStep(
                                        pack = pack,
                                        deal = deal,
                                        gender = gender,
                                        onDeal = { dealt ->
                                            nameIndex = dealt.nameIndex
                                            townIndex = dealt.townIndex
                                            jobIndex = dealt.jobIndex
                                        },
                                        onGender = { gender = it },
                                    )
                                }
                                3 -> OnboardingFrame(
                                    step = step,
                                    line = STEP_LINES[step],
                                    onBack = back,
                                    primary = { PressButton(text = "Continue", onClick = next, enabled = placement != null) },
                                ) {
                                    PlacementStep(selected = placementIndex, onSelect = { placementIndex = it })
                                }
                                4 -> OnboardingFrame(
                                    step = step,
                                    line = STEP_LINES[step],
                                    onBack = back,
                                    primary = { PressButton(text = "Continue", onClick = next) },
                                ) {
                                    PaceStep(selected = paceIndex, onSelect = { paceIndex = it })
                                }
                                else -> OnboardingFrame(
                                    step = step,
                                    line = STEP_LINES[step],
                                    onBack = back,
                                    primary = {
                                        ReminderFinish(
                                            enabled = placement != null && deal != null && !saving,
                                            saving = saving,
                                            onFinish = {
                                                val identity = pack.names.getOrNull(deal?.nameIndex ?: -1)
                                                val town = pack.towns.getOrNull(deal?.townIndex ?: -1)
                                                val job = pack.jobs.getOrNull(deal?.jobIndex ?: -1)
                                                if (identity != null && town != null && job != null) {
                                                    model.finish(
                                                        placement = placement ?: Placement.FROM_ZERO,
                                                        pace = pace,
                                                        hour = hour,
                                                        remindersOn = reminder == ReminderChoice.ON,
                                                        legend = LegendProfile(
                                                            first = identity.first,
                                                            patronymic = identity.patronymic,
                                                            surname = identity.surname,
                                                            gender = identity.gender,
                                                            townRu = town.ru,
                                                            jobRu = job.ru,
                                                            slots = emptyMap(),
                                                        ),
                                                        groups = reference.cipherGroups,
                                                        onDone = onDone,
                                                    )
                                                }
                                            },
                                        )
                                    },
                                ) {
                                    ReminderStep(
                                        hour = hour,
                                        onHour = { hour = it },
                                        choice = reminder,
                                        onRemindMe = requestReminder,
                                        onNotNow = { reminder = ReminderChoice.OFF },
                                        error = saveError,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
