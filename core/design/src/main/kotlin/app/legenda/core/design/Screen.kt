package app.legenda.core.design

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun Screen(
    title: String?,
    onBack: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val colors = Lg.colors
    Scaffold(
        containerColor = colors.wall,
        topBar = {
            if (title != null || onBack != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onBack != null) {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clickable(onClick = onBack),
                            contentAlignment = Alignment.Center,
                        ) {
                            LgIconView(icon = LgIcon.BACK, contentDescription = "Back", tint = colors.ink)
                        }
                    }
                    Text(
                        text = title.orEmpty(),
                        style = Lg.type.heading,
                        color = colors.ink,
                        modifier = Modifier.padding(start = 8.dp).weight(1f),
                    )
                    actions()
                }
            }
        },
        bottomBar = bottomBar,
    ) { padding ->
        content(padding)
    }
}
