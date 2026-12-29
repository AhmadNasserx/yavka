package app.legenda.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import app.legenda.core.design.Lg
import app.legenda.core.design.PressButton
import app.legenda.core.design.Tone
import app.legenda.core.engine.model.LegendPack
import app.legenda.feature.home.logic.Identities
import app.legenda.feature.home.logic.IdentityDeal
import kotlin.random.Random

/** The line of the cover step. Shared by the onboarding flow and the cover screen. */
internal const val COVER_LINE = "Choose the cover you will answer to. Shuffle until one fits."

/**
 * Choose or shuffle a cover. Two equal choices for the gender; the name always matches it.
 * A first cover is dealt when [deal] is null.
 */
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
    Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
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
