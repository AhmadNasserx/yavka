package app.legenda.feature.home

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.legenda.core.audio.Audio
import app.legenda.core.design.ChoiceCard
import app.legenda.core.design.ChoiceState
import app.legenda.core.design.Lg
import app.legenda.core.design.Panel
import app.legenda.core.design.PressButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.SpeakerButton
import app.legenda.core.design.Tone
import app.legenda.core.engine.model.LegendPack
import app.legenda.feature.home.logic.DecodeQuestion
import app.legenda.feature.home.logic.Identities
import app.legenda.feature.home.logic.IdentityDeal
import app.legenda.feature.home.logic.Placement
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Three real words the learner already reads. Instant feedback, one question at a time. */
@Composable
fun DecodeStep(questions: List<DecodeQuestion>, onDone: () -> Unit) {
    val colors = Lg.colors
    val context = LocalContext.current.applicationContext
    val audio = Audio.get(context)
    val scope = rememberCoroutineScope()
    var question by rememberSaveable { mutableIntStateOf(0) }
    var picked by rememberSaveable { mutableIntStateOf(-1) }
    val current = questions.getOrNull(question) ?: return
    val answered = picked >= 0
    val correct = picked == current.answer
    val meaning = current.choices[current.answer]

    Text("What does it say?", style = Lg.type.heading, color = colors.ink)
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RussianText(current.ru, style = Lg.type.russianHero, color = colors.ink, modifier = Modifier.weight(1f))
            SpeakerButton(onClick = { scope.launch { audio.speak(current.ru) } })
        }
        VoiceMissingNotice(modifier = Modifier.padding(top = Lg.space.sm))
    }
    current.choices.forEachIndexed { index, meaningText ->
        val state = when {
            !answered -> ChoiceState.IDLE
            index == current.answer -> ChoiceState.CORRECT
            index == picked -> ChoiceState.WRONG
            else -> ChoiceState.DIMMED
        }
        ChoiceCard(text = meaningText, state = state, onClick = { if (!answered) picked = index })
    }
    if (answered) {
        Text(
            text = if (correct) "Right. ${current.ru} means $meaning." else "Not quite. ${current.ru} means $meaning.",
            style = Lg.type.body,
            color = colors.ink,
        )
        val last = question == questions.size - 1
        PressButton(
            text = if (last) "Continue" else "Next word",
            onClick = {
                if (last) {
                    onDone()
                } else {
                    question += 1
                    picked = -1
                }
            },
        )
    }
}

/** Choose or shuffle a cover. Two equal choices for the gender; the name always matches it. */
@Composable
fun IdentityStep(
    pack: LegendPack,
    deal: IdentityDeal?,
    gender: String,
    onDeal: (IdentityDeal) -> Unit,
    onGender: (String) -> Unit,
) {
    LaunchedEffect(deal) {
        if (deal == null) onDeal(Identities.shuffle(pack, gender, null, Random.Default))
    }
    val current = deal ?: return
    val name = pack.names[current.nameIndex]
    val town = pack.towns[current.townIndex]
    val job = pack.jobs[current.jobIndex]
    IdentityCard(
        first = name.first,
        patronymic = name.patronymic,
        surname = name.surname,
        gender = name.gender,
        townRu = town.ru,
        townEn = town.en,
        jobRu = job.ru,
        jobEn = job.en,
    )
    PressButton(
        text = "Shuffle the cover",
        onClick = { onDeal(Identities.shuffle(pack, gender, current, Random.Default)) },
        tone = Tone.PLAIN,
    )
    Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Lg.space.sm)) {
        GenderChoice("Male cover", selected = gender == "m", modifier = Modifier.weight(1f)) {
            if (gender != "m") {
                onGender("m")
                onDeal(Identities.switchGender(pack, "m", current, Random.Default))
            }
        }
        GenderChoice("Female cover", selected = gender == "f", modifier = Modifier.weight(1f)) {
            if (gender != "f") {
                onGender("f")
                onDeal(Identities.switchGender(pack, "f", current, Random.Default))
            }
        }
    }
}

@Composable
private fun GenderChoice(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    PressButton(
        text = text,
        onClick = onClick,
        tone = if (selected) Tone.PRIMARY else Tone.PLAIN,
        modifier = modifier,
    )
}

private val PLACEMENT_COPY = mapOf(
    Placement.FROM_ZERO to ("From zero" to "Start with the alphabet, then the first stage."),
    Placement.READ_CYRILLIC to ("I can read Cyrillic" to "Stage 1 opens, and the alphabet counts as done."),
    Placement.GET_BY to ("I get by" to "Stage 2 opens now. A stage exam can open more."),
    Placement.COMFORTABLE to ("I am comfortable" to "Stage 3 opens now. A stage exam can open more."),
)

@Composable
fun PlacementStep(selected: Int, onSelect: (Int) -> Unit) {
    Placement.entries.forEachIndexed { index, placement ->
        val (title, detail) = PLACEMENT_COPY.getValue(placement)
        ChoiceCard(
            text = title,
            supporting = detail,
            state = if (index == selected) ChoiceState.SELECTED else ChoiceState.IDLE,
            onClick = { onSelect(index) },
        )
    }
}
