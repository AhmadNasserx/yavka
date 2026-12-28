package app.legenda.feature.session

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LgIconView
import app.legenda.core.design.ProgressStrip

/** Close, the progress strip that only moves forward, and the mustard combo strip at 5, 10 and 15. */
@Composable
internal fun SessionTopBar(ui: SessionUi, showProgress: Boolean, onClose: () -> Unit) {
    val colors = Lg.colors
    Column(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Lg.space.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable(role = Role.Button, onClick = onClose)
                    .semantics { contentDescription = "Close session" },
                contentAlignment = Alignment.Center,
            ) {
                LgIconView(icon = LgIcon.CLOSE, contentDescription = null, tint = colors.ink)
            }
            if (showProgress) {
                val percent = (ui.progress * 100).toInt()
                ProgressStrip(
                    progress = ui.progress,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = Lg.space.sm)
                        .semantics { contentDescription = "Progress $percent percent" },
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
        }
        if (showProgress) ComboStrip(ui.comboBanner)
    }
}

@Composable
private fun ComboStrip(count: Int?) {
    val colors = Lg.colors
    var last by remember { mutableStateOf(0) }
    count?.let { last = it }
    AnimatedVisibility(
        visible = count != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(COMBO_HEIGHT)
                .padding(horizontal = Lg.space.sm)
                .background(colors.mustard, Lg.shape.small)
                .padding(horizontal = Lg.space.md)
                .semantics { contentDescription = "$last in a row" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Lg.space.xs),
        ) {
            Text(
                text = "$last",
                style = Lg.type.poster.copy(fontSize = COMBO_NUMERAL_SP, lineHeight = COMBO_NUMERAL_SP),
                color = colors.onMustard,
            )
            Text("in a row", style = Lg.type.label, color = colors.onMustard)
        }
    }
}

private val COMBO_HEIGHT = 40.dp
private val COMBO_NUMERAL_SP = 28.sp
