package app.legenda.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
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
import app.legenda.core.design.LocalShowStress
import app.legenda.core.design.PressButton
import app.legenda.core.design.Screen
import app.legenda.core.engine.model.LegendPack
import app.legenda.feature.home.logic.IdentityDeal
import app.legenda.feature.home.logic.OnboardingSteps

/**
 * The cover step on its own: the same frame and identity card as the onboarding step.
 * The gender and the deal are kept through rotation. [onDone] gets the cover the learner chose.
 */
@Composable
fun CoverScreen(
    pack: LegendPack,
    onDone: (IdentityDeal) -> Unit,
    modifier: Modifier = Modifier,
    line: String = COVER_LINE,
    onBack: (() -> Unit)? = null,
) {
    var gender by rememberSaveable { mutableStateOf("m") }
    var nameIndex by rememberSaveable { mutableIntStateOf(-1) }
    var townIndex by rememberSaveable { mutableIntStateOf(0) }
    var jobIndex by rememberSaveable { mutableIntStateOf(0) }
    val deal = if (nameIndex >= 0) IdentityDeal(nameIndex, townIndex, jobIndex) else null

    Screen(title = null, onBack = null) { padding ->
        CompositionLocalProvider(LocalShowStress provides true) {
            Box(modifier = modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
                OnboardingFrame(
                    step = OnboardingSteps.COVER,
                    line = line,
                    onBack = onBack,
                    primary = {
                        PressButton(text = "This cover", onClick = { deal?.let(onDone) })
                    },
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
            }
        }
    }
}
