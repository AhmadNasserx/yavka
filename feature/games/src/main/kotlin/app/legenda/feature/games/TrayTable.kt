package app.legenda.feature.games

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.legenda.core.design.LocalReduceMotion
import app.legenda.core.design.Lg
import app.legenda.core.design.RussianText
import app.legenda.core.engine.model.TrayItem

private const val COLUMNS = 3

/**
 * The tray: items in rows of three, each an emoji with its Russian word under it when [showWords]
 * is set. A cloth slides over the tray when [covered]; with reduced motion it only fades.
 */
@Composable
fun TrayTable(
    items: List<TrayItem>,
    showWords: Boolean,
    covered: Boolean,
    onTap: (TrayItem) -> Unit,
) {
    val colors = Lg.colors
    val reduceMotion = LocalReduceMotion.current
    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRoundRect(
                        color = colors.mustardEdge,
                        topLeft = Offset(0f, TRAY_EDGE.toPx()),
                        size = size,
                        cornerRadius = CornerRadius(TRAY_CORNER.toPx()),
                    )
                    drawRoundRect(
                        color = colors.mustardSoft,
                        size = Size(size.width, size.height - TRAY_EDGE.toPx()),
                        cornerRadius = CornerRadius(TRAY_CORNER.toPx()),
                    )
                }
                .padding(start = Lg.space.md, end = Lg.space.md, top = Lg.space.md, bottom = Lg.space.md + TRAY_EDGE),
            verticalArrangement = Arrangement.spacedBy(Lg.space.sm),
        ) {
            items.chunked(COLUMNS).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
                    row.forEach { item ->
                        ItemCell(item, showWords, enabled = !covered, onTap = onTap, modifier = Modifier.weight(1f))
                    }
                    repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        AnimatedVisibility(
            visible = covered,
            modifier = Modifier.matchParentSize(),
            enter = if (reduceMotion) {
                fadeIn(tween(durationMillis = 160))
            } else {
                fadeIn(tween(durationMillis = 180)) + slideInVertically(tween(durationMillis = 220)) { -it / 3 }
            },
            exit = fadeOut(tween(durationMillis = 140)),
        ) {
            Cloth(Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun ItemCell(
    item: TrayItem,
    showWords: Boolean,
    enabled: Boolean,
    onTap: (TrayItem) -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier = modifier
            .heightIn(min = ITEM_MIN_HEIGHT)
            .clickable(enabled = enabled && showWords, role = Role.Button, onClickLabel = "Say ${item.ru}") {
                onTap(item)
            }
            .semantics { contentDescription = if (showWords) "${item.ru}, ${item.en}" else item.en }
            .padding(vertical = Lg.space.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Lg.space.xs),
    ) {
        Text(
            text = item.emoji,
            style = Lg.type.poster.copy(fontSize = 46.sp, lineHeight = 52.sp),
            color = Lg.colors.ink,
        )
        if (showWords) {
            RussianText(
                text = item.ru,
                style = Lg.type.label.copy(textAlign = TextAlign.Center),
                modifier = Modifier.widthIn(max = 110.dp),
            )
        }
    }
}

@Composable
private fun Cloth(modifier: Modifier) {
    val colors = Lg.colors
    Box(
        modifier = modifier
            .drawBehind {
                drawRoundRect(
                    color = colors.primaryEdge,
                    topLeft = Offset(0f, TRAY_EDGE.toPx()),
                    size = size,
                    cornerRadius = CornerRadius(TRAY_CORNER.toPx()),
                )
                drawRoundRect(
                    color = colors.primarySoft,
                    size = Size(size.width, size.height - TRAY_EDGE.toPx()),
                    cornerRadius = CornerRadius(TRAY_CORNER.toPx()),
                )
                drawLine(
                    color = colors.primary,
                    start = Offset(size.width * 0.5f, 0f),
                    end = Offset(size.width * 0.5f, size.height),
                    strokeWidth = 2.dp.toPx(),
                )
            }
            .semantics { contentDescription = "A cloth covers the tray" },
    )
}

private val TRAY_EDGE = 6.dp
private val ITEM_MIN_HEIGHT = 64.dp
private val TRAY_CORNER = 6.dp
