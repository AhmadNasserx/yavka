package app.legenda.feature.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.min
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LgIconView

val TAB_LABELS = listOf("Route", "Field", "Archive", "File")
val TAB_LABELS_RU = listOf("Маршрут", "Поле", "Архив", "Дело")
private val TAB_ICONS = listOf(LgIcon.ROUTE, LgIcon.FIELD, LgIcon.ARCHIVE, LgIcon.FILE)
private const val SELECTED_WEIGHT = 1.6f
private const val IDLE_WEIGHT = 1f
private const val WEIGHT_MILLIS = 180

/** Tab labels grow with the text size only up to this factor, so each word stays on one line. */
private const val BAR_FONT_CAP = 1.25f

/**
 * The app's own tab bar. The selected tab is a filled block with a printed edge and a wider
 * share of the bar, so the choice does not depend on colour alone.
 */
@Composable
fun BottomBar(selected: Int, russian: Boolean, onSelect: (Int) -> Unit) {
    val colors = Lg.colors
    val labels = if (russian) TAB_LABELS_RU else TAB_LABELS
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        labels.forEachIndexed { index, label ->
            BarTab(
                label = label,
                icon = TAB_ICONS[index],
                selected = index == selected,
                onClick = { onSelect(index) },
            )
        }
    }
}

@Composable
private fun tabWeight(selected: Boolean): Float {
    val weight by animateFloatAsState(
        targetValue = if (selected) SELECTED_WEIGHT else IDLE_WEIGHT,
        animationSpec = tween(durationMillis = WEIGHT_MILLIS),
        label = "tab weight",
    )
    return weight
}

@Composable
private fun RowScope.BarTab(
    label: String,
    icon: LgIcon,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = Lg.colors
    val shape = Lg.shape.medium
    val block = if (selected) colors.primarySoft else Color.Transparent
    val ink = if (selected) colors.ink else colors.inkMuted
    val base = if (selected) Lg.type.bodyStrong else Lg.type.label
    val fontScale = LocalDensity.current.fontScale
    val cappedSize = (base.fontSize.value * min(fontScale, BAR_FONT_CAP) / fontScale).sp
    Box(
        modifier = Modifier
            .weight(tabWeight(selected))
            .defaultMinSize(minHeight = 56.dp)
            .clip(shape)
            .background(block, shape)
            .drawBehind {
                if (selected) {
                    val edge = 3.dp.toPx()
                    drawRect(
                        color = colors.primary,
                        topLeft = Offset(0f, size.height - edge),
                        size = Size(size.width, edge),
                    )
                }
            }
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            LgIconView(icon = icon, contentDescription = null, tint = ink)
            Text(
                text = label,
                style = base.copy(fontSize = cappedSize),
                color = ink,
                textAlign = TextAlign.Center,
            )
        }
    }
}
