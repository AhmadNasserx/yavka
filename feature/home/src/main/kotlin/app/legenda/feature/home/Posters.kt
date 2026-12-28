package app.legenda.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LgIconView
import app.legenda.core.design.Poster
import app.legenda.core.design.PosterPattern
import app.legenda.core.design.RussianText
import app.legenda.core.design.stageColor
import app.legenda.core.engine.model.Stage

/** The print pattern of a stage. Neighbouring stages never share one. */
fun stagePattern(stage: Int): PosterPattern = when (stage % 3) {
    1 -> PosterPattern.RAYS
    2 -> PosterPattern.STRIPES
    else -> PosterPattern.DOTS
}

/** The ink of a stage, toned for the current theme. */
@Composable
fun stageInk(stage: Int): Color = stageColor(stage, Lg.colors.isDark)

/** A full-width stage band: poster type title, Russian title, CEFR and ILR, and why it is shut when it is. */
@Composable
fun StageBand(stage: Stage, locked: Boolean, opensAfter: String?, modifier: Modifier = Modifier) {
    val content = LocalContentColor.current
    Poster(
        ink = stageInk(stage.number),
        modifier = modifier.fillMaxWidth(),
        pattern = stagePattern(stage.number),
        rayCentre = Offset(0.85f, 0.2f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Lg.space.gutter, vertical = Lg.space.lg),
            verticalArrangement = Arrangement.spacedBy(Lg.space.xs),
        ) {
            Text(stage.title, style = Lg.type.poster)
            RussianText(stage.titleRu, style = Lg.type.heading, color = content)
            Row(horizontalArrangement = Arrangement.spacedBy(Lg.space.sm)) {
                PosterTag("CEFR ${stage.cefr}")
                PosterTag("ILR ${stage.ilr}")
            }
            if (locked && opensAfter != null) {
                Text(opensAfter, style = Lg.type.small)
            }
        }
    }
}

/** A small printed tag on a poster: outlined, no fill. */
@Composable
fun PosterTag(text: String) {
    Box(
        modifier = Modifier
            .border(1.5.dp, LocalContentColor.current, Lg.shape.small)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(text, style = Lg.type.label)
    }
}

/** Back on a poster: the icon takes the poster's content colour. */
@Composable
fun PosterBackButton(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(role = Role.Button, onClick = onBack),
        contentAlignment = Alignment.Center,
    ) {
        LgIconView(icon = LgIcon.BACK, contentDescription = "Back", tint = LocalContentColor.current)
    }
}

/** A thin progress line drawn in the poster's content colour. */
@Composable
fun PosterProgress(progress: Float, modifier: Modifier = Modifier) {
    val ink = LocalContentColor.current
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .semantics { contentDescription = "Step progress" },
    ) {
        val corner = CornerRadius(4.dp.toPx())
        drawRoundRect(color = ink.copy(alpha = TRACK_ALPHA), cornerRadius = corner)
        drawRoundRect(
            color = ink,
            size = Size(size.width * progress.coerceIn(0f, 1f), size.height),
            cornerRadius = corner,
        )
    }
}

private const val TRACK_ALPHA = 0.3f
