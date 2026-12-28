package app.legenda.core.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val SheetTopCorners = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
private val EdgeHeight = 6.dp
private val VoronSize = 64.dp
private val VoronGap = 12.dp

/** How far Voron's feet reach below the top edge of the sheet; the rest of him stands above it. */
private val VoronFeet = 18.dp

/**
 * Verdict panel for an answered exercise. Slides up from the bottom of its parent with a fade,
 * or only fades when reduced motion is on. Continue takes focus when the sheet shows and is the
 * only primary action. [extra] adds controls (such as a play button) above Continue.
 *
 * Voron stands on the top edge: his feet sit [VoronFeet] into the sheet. He is a sibling of the
 * clipped sheet rather than part of it, and the enter and exit use unclipped size changes, so the
 * overlap is never cut off.
 */
@Composable
fun VerdictSheet(
    visible: Boolean,
    correct: Boolean,
    title: String,
    detail: String?,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    extra: @Composable ColumnScope.() -> Unit = {},
) {
    val colors = Lg.colors
    val reduceMotion = LocalReduceMotion.current
    val continueFocus = remember { FocusRequester() }
    LaunchedEffect(visible) {
        if (visible) continueFocus.requestFocus()
    }
    val enter = if (reduceMotion) {
        fadeIn(tween(durationMillis = 160))
    } else {
        fadeIn(tween(durationMillis = 160)) +
            expandVertically(clip = false) +
            slideInVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { it / 2 }
    }
    val exit = if (reduceMotion) {
        fadeOut(tween(durationMillis = 120))
    } else {
        fadeOut(tween(durationMillis = 120)) +
            shrinkVertically(clip = false) +
            slideOutVertically { it / 2 }
    }
    val ink = verdictInk(correct, colors)
    val soft = if (correct) colors.goodSoft else colors.redSoft
    AnimatedVisibility(
        visible = visible,
        modifier = modifier.fillMaxWidth(),
        enter = enter,
        exit = exit,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().clip(SheetTopCorners).background(soft)) {
                Box(modifier = Modifier.fillMaxWidth().height(EdgeHeight).background(ink))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = Lg.space.gutter,
                            top = Lg.space.md,
                            end = Lg.space.gutter,
                            bottom = Lg.space.lg,
                        ),
                    verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Spacer(Modifier.width(VoronSize + VoronGap))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                            verticalArrangement = Arrangement.spacedBy(Lg.space.xs),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                LgIconView(
                                    icon = if (correct) LgIcon.CHECK else LgIcon.CLOSE,
                                    contentDescription = null,
                                    tint = ink,
                                )
                                Spacer(Modifier.width(Lg.space.xs))
                                Text(title, style = Lg.type.title, color = ink)
                            }
                            if (detail != null) {
                                Text(detail, style = Lg.type.body, color = colors.ink)
                            }
                        }
                    }
                    extra()
                    PressButton(
                        text = "Continue",
                        onClick = onContinue,
                        modifier = Modifier.fillMaxWidth().focusRequester(continueFocus),
                    )
                }
            }
            Voron(
                mood = if (correct) VoronMood.GLAD else VoronMood.ALERT,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = Lg.space.gutter, y = VoronFeet - VoronSize)
                    .size(VoronSize),
            )
        }
    }
}
