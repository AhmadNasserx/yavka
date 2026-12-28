package app.legenda.core.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

enum class LgIcon {
    ROUTE, FIELD, ARCHIVE, FILE, BACK, CLOSE, CHECK, LOCK, PLAY, SPEAKER, MIC, RADIO, EYE, KEY, MASK,
    MATCH, CLOCK, GEAR, SEARCH, BOOK, ARROW, STAR, SHIELD, TRAY, CIPHER, SLOW,
}

/** Placeholder glyph until the icon set lands. */
@Composable
fun LgIconView(
    icon: LgIcon,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Lg.colors.ink,
) {
    Box(
        modifier = modifier
            .size(24.dp)
            .semantics { this.contentDescription = contentDescription ?: icon.name },
        contentAlignment = Alignment.Center,
    ) {
        Text(icon.name.take(1), color = tint, style = Lg.type.label)
    }
}
