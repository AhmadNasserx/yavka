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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val SheetTopCorners = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)

/**
 * Verdict panel for an answered exercise. Slides up from the bottom of its parent with a fade,
 * or only fades when reduced motion is on. Continue takes focus when the sheet shows and is the
 * only primary action. [extra] adds controls (such as a play button) above Continue.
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
            expandVertically() +
            slideInVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { it / 2 }
    }
    val exit = if (reduceMotion) {
        fadeOut(tween(durationMillis = 120))
    } else {
        fadeOut(tween(durationMillis = 120)) +
            shrinkVertically() +
            slideOutVertically { it / 2 }
    }
    val ink = verdictInk(correct, colors)
    AnimatedVisibility(
        visible = visible,
        modifier = modifier.fillMaxWidth(),
        enter = enter,
        exit = exit,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (correct) colors.tealSoft else colors.redSoft, SheetTopCorners)
                .padding(Lg.space.lg),
            verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Voron(
                    mood = if (correct) VoronMood.GLAD else VoronMood.ALERT,
                    modifier = Modifier.size(64.dp),
                )
                Spacer(Modifier.width(Lg.space.md))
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
                        Text(title, style = Lg.type.heading, color = ink)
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
}
