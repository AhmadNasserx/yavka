package app.legenda.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.legenda.core.design.Lg
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.PosterSheet
import app.legenda.core.design.PressButton
import app.legenda.core.design.Tone
import app.legenda.core.design.Voron
import app.legenda.core.design.VoronMedallion
import app.legenda.core.design.VoronMood
import app.legenda.feature.home.logic.OnboardingSteps

internal const val ONBOARDING_STEPS = OnboardingSteps.COUNT

/** Step 1: a full red poster with rays. Voron in a medallion, the line in poster type, Start pinned below. */
@Composable
fun IntroPoster(line: String, onStart: () -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val medallion = maxWidth * MEDALLION_SHARE
        Poster(
            ink = Lg.colors.red,
            modifier = Modifier.fillMaxSize(),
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
                Spacer(Modifier.weight(0.6f))
                VoronMedallion(mood = VoronMood.TALKING, size = medallion)
                Spacer(Modifier.height(Lg.space.xl))
                Text(line, style = Lg.type.poster, textAlign = TextAlign.Center)
                Spacer(Modifier.weight(1f))
                PressButton(text = "Start", onClick = onStart, tone = Tone.PLAIN)
            }
        }
    }
}

/**
 * Steps 2 to 6: a red poster band at the top with back (when [onBack] is given), progress and Voron's line, the content on
 * a paper sheet that overlaps the band, and the primary action pinned at the bottom.
 */
@Composable
fun OnboardingFrame(
    step: Int,
    line: String,
    onBack: (() -> Unit)?,
    primary: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    Column(modifier = Modifier.fillMaxSize()) {
        Poster(
            ink = Lg.colors.red,
            modifier = Modifier.fillMaxWidth().heightIn(min = BAND_MIN_HEIGHT),
            pattern = PosterPattern.RAYS,
            rayCentre = Offset(0.5f, 0.1f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(end = Lg.space.gutter, bottom = SHEET_OVERLAP + Lg.space.md),
                verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
            ) {
                // The 48dp back touch target starts 8dp in, so its icon sits close to the gutter.
                Row(modifier = Modifier.padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (step > 0 && onBack != null) {
                        PosterBackButton(onBack = onBack)
                    }
                    Spacer(Modifier.weight(1f))
                    Text("Step ${step + 1} of $ONBOARDING_STEPS", style = Lg.type.label)
                }
                PosterProgress(
                    progress = (step + 1).toFloat() / ONBOARDING_STEPS,
                    modifier = Modifier.padding(start = Lg.space.gutter),
                )
                Row(modifier = Modifier.padding(start = Lg.space.gutter), verticalAlignment = Alignment.Top) {
                    Voron(mood = VoronMood.TALKING, modifier = Modifier.size(72.dp))
                    Spacer(Modifier.width(Lg.space.md))
                    Text(line, style = Lg.type.heading, modifier = Modifier.weight(1f).padding(top = Lg.space.sm))
                }
            }
        }
        PosterSheet(
            modifier = Modifier.weight(1f),
            overlap = SHEET_OVERLAP,
            padding = PaddingValues(0.dp),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .verticalScroll(scroll)
                        .heightIn(min = maxHeight)
                        .padding(start = Lg.space.gutter, end = Lg.space.gutter, top = Lg.space.xl, bottom = Lg.space.lg),
                    verticalArrangement = Arrangement.spacedBy(Lg.space.md, Alignment.CenterVertically),
                    content = content,
                )
            }
        }
        if (primary != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = Lg.space.gutter, vertical = Lg.space.md),
            ) {
                primary()
            }
        }
    }
}

private val BAND_MIN_HEIGHT = 200.dp
private val SHEET_OVERLAP = 20.dp
private const val MEDALLION_SHARE = 0.62f
