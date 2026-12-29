package app.legenda.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextAlign
import app.legenda.core.design.Lg
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PressButton
import app.legenda.core.design.RussianText
import app.legenda.core.design.Tone
import app.legenda.core.design.VoronMedallion
import app.legenda.core.design.VoronMood
import app.legenda.core.engine.model.LegendPack
import app.legenda.feature.home.logic.IdentityDeal

private const val MEDALLION_SHARE = 0.5f
private const val MEDALLION_MAX_HEIGHT_SHARE = 0.4f

/**
 * The confirmation after "This cover": the chosen name on a red poster, Voron glad, and a way back
 * to the cover step. The poster runs under the status bar; the button clears the home indicator.
 */
@Composable
fun CoverChosen(
    pack: LegendPack,
    deal: IdentityDeal,
    onChooseAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = pack.names[deal.nameIndex]
    Poster(
        ink = Lg.colors.red,
        modifier = modifier.fillMaxSize(),
        pattern = PosterPattern.RAYS,
        rayCentre = Offset(0.5f, 0.42f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = Lg.space.gutter, vertical = Lg.space.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // The subject sits in the free space and scrolls only when large text does not fit.
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val medallion = minOf(maxWidth * MEDALLION_SHARE, maxHeight * MEDALLION_MAX_HEIGHT_SHARE)
                val content = LocalContentColor.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    VoronMedallion(mood = VoronMood.GLAD, size = medallion)
                    Spacer(Modifier.height(Lg.space.xl))
                    RussianText(
                        text = name.first,
                        style = Lg.type.russianHero,
                        color = content,
                    )
                    RussianText(
                        text = name.surname,
                        style = Lg.type.russianHero,
                        color = content,
                    )
                    Spacer(Modifier.height(Lg.space.lg))
                    Text(
                        text = "This is the name you will answer to.",
                        style = Lg.type.heading,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Spacer(Modifier.height(Lg.space.lg))
            PressButton(text = "Choose again", onClick = onChooseAgain, tone = Tone.PLAIN)
        }
    }
}
