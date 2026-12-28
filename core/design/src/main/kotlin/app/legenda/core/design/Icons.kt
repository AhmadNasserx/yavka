package app.legenda.core.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

enum class LgIcon {
    ROUTE, FIELD, ARCHIVE, FILE, BACK, CLOSE, CHECK, LOCK, PLAY, SPEAKER, MIC, RADIO, EYE, KEY, MASK,
    MATCH, CLOCK, GEAR, SEARCH, BOOK, ARROW, STAR, SHIELD, TRAY, CIPHER, SLOW,
}

/**
 * One flat glyph drawn on a 24 unit grid, filled in [tint]. Pass a null [contentDescription]
 * for decorative icons; they are hidden from accessibility.
 */
@Composable
fun LgIconView(
    icon: LgIcon,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Lg.colors.ink,
) {
    val label = contentDescription
    val semanticsModifier = if (label == null) {
        Modifier.clearAndSetSemantics {}
    } else {
        Modifier.semantics {
            this.contentDescription = label
            role = Role.Image
        }
    }
    Canvas(modifier = modifier.size(24.dp).then(semanticsModifier)) {
        val path = lgIconPath(icon)
        val factor = size.minDimension / GRID
        withTransform({ scale(factor, factor, Offset.Zero) }) {
            drawPath(path, tint)
        }
    }
}

private const val GRID = 24f
