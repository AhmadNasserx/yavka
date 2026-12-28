package app.legenda.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

private val KeyRows = listOf(
    "ЙЦУКЕНГШЩЗХЪ",
    "ФЫВАПРОЛДЖЭ",
    "ЯЧСМИТЬБЮ",
)

@Composable
fun CyrillicKeyboard(
    onKey: (Char) -> Unit,
    onBackspace: () -> Unit,
    onSpace: () -> Unit,
    modifier: Modifier = Modifier,
    dimmed: Set<Char> = emptySet(),
) {
    val colors = Lg.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        KeyRows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { letter ->
                    val isDimmed = letter in dimmed
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDimmed) colors.surface else colors.raised)
                            .clickable(enabled = !isDimmed) { onKey(letter) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            letter.toString(),
                            style = Lg.type.bodyStrong,
                            color = if (isDimmed) colors.inkMuted else colors.ink,
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .weight(2f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.raised)
                    .clickable(onClick = onBackspace),
                contentAlignment = Alignment.Center,
            ) {
                Text("Delete", style = Lg.type.label, color = colors.ink)
            }
            Box(
                modifier = Modifier
                    .weight(5f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.raised)
                    .clickable(onClick = onSpace),
                contentAlignment = Alignment.Center,
            ) {
                Text("Space", style = Lg.type.label, color = colors.ink)
            }
        }
    }
}
