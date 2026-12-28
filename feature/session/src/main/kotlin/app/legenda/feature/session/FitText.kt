package app.legenda.feature.session

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp

/**
 * Centred text at the largest whole size from [maxSp] down to [minSp] that fits the width in at most
 * [maxLines] lines. Below [minSp] the text stays at [minSp] and may wrap further.
 */
@Composable
internal fun FitText(
    text: AnnotatedString,
    style: TextStyle,
    color: Color,
    maxSp: Int,
    minSp: Int,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val widthPx = constraints.maxWidth
        var size = maxSp
        while (size > minSp && measurer.measure(
                text = text,
                style = style.copy(fontSize = size.sp, lineHeight = (size * LINE_HEIGHT).sp),
                maxLines = maxLines,
                constraints = Constraints(maxWidth = widthPx),
            ).hasVisualOverflow
        ) {
            size--
        }
        Text(
            text = text,
            style = style.copy(fontSize = size.sp, lineHeight = (size * LINE_HEIGHT).sp, textAlign = TextAlign.Center),
            color = color,
            maxLines = maxLines,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Plain-text convenience for [FitText]. */
@Composable
internal fun FitText(
    text: String,
    style: TextStyle,
    color: Color,
    maxSp: Int,
    minSp: Int,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) = FitText(AnnotatedString(text), style, color, maxSp, minSp, modifier, maxLines)

private const val LINE_HEIGHT = 1.2f
