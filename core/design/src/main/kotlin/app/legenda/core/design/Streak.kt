package app.legenda.core.design

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.unit.dp

@Composable
fun StreakMatch(count: Int, lit: Boolean, modifier: Modifier = Modifier) {
    val colors = Lg.colors
    Row(
        modifier = modifier.semantics { contentDescription = "Streak $count days" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LgIconView(
            icon = LgIcon.MATCH,
            contentDescription = null,
            tint = if (lit) colors.mustard else colors.line,
        )
        Text("$count", style = Lg.type.bodyStrong, color = colors.ink)
    }
}
