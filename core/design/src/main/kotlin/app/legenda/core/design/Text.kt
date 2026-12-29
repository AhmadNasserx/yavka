package app.legenda.core.design

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import app.legenda.core.engine.text.Pronunciation

private const val STRESS_MARK = "\u0301"

private fun rubikWeight(weight: Int, value: FontWeight): Font = Font(
    resId = R.font.rubik,
    weight = value,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

private val RubikFamily = FontFamily(
    rubikWeight(400, FontWeight.Normal),
    rubikWeight(500, FontWeight.Medium),
    rubikWeight(600, FontWeight.SemiBold),
)

private val OswaldFamily = FontFamily(
    Font(
        resId = R.font.oswald,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
)

private val MarckScriptFamily = FontFamily(Font(resId = R.font.marck_script))

data class LgType(
    val poster: TextStyle = TextStyle(
        fontFamily = OswaldFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 40.sp,
        lineHeight = 42.sp,
    ),
    val title: TextStyle = TextStyle(
        fontFamily = OswaldFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
    ),
    val heading: TextStyle = TextStyle(
        fontFamily = RubikFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
    ),
    val body: TextStyle = TextStyle(
        fontFamily = RubikFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    val bodyStrong: TextStyle = TextStyle(
        fontFamily = RubikFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    val label: TextStyle = TextStyle(
        fontFamily = RubikFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    val small: TextStyle = TextStyle(
        fontFamily = RubikFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    val russianHero: TextStyle = TextStyle(
        fontFamily = RubikFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 34.sp,
        lineHeight = 44.sp,
    ),
    val russian: TextStyle = TextStyle(
        fontFamily = RubikFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 32.sp,
    ),
    val cursive: TextStyle = TextStyle(
        fontFamily = MarckScriptFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 34.sp,
        lineHeight = 44.sp,
    ),
)

@Composable
fun RussianText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Lg.type.russian,
    color: Color = Lg.colors.ink,
    showStress: Boolean = LocalShowStress.current,
) {
    Text(
        text = if (showStress) text else text.replace(STRESS_MARK, ""),
        modifier = modifier,
        style = style,
        color = color,
    )
}

/**
 * How a Russian text is said, in English letters, shown under the Russian. Shows nothing when the
 * setting is off, the text is blank or it has no Cyrillic. Hidden from screen readers, because the
 * Russian itself is already read out.
 */
@Composable
fun PronunciationText(
    ru: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Lg.type.label,
    color: Color = Lg.colors.inkMuted,
    textAlign: TextAlign? = null,
) {
    if (!LocalShowPronunciation.current || !hasCyrillic(ru)) return
    val latin = remember(ru) { Pronunciation.of(ru) }
    if (latin.isBlank()) return
    Text(
        text = latin,
        modifier = modifier.clearAndSetSemantics {},
        style = style,
        color = color,
        textAlign = textAlign,
    )
}

internal fun hasCyrillic(text: String): Boolean = text.any { it in '\u0400'..'\u04FF' }

/** Cursive script has no stress mark glyphs, so stress marks are always removed here. */
@Composable
fun CursiveText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Lg.colors.ink,
) {
    Text(
        text = text.replace(STRESS_MARK, ""),
        modifier = modifier,
        style = Lg.type.cursive,
        color = color,
    )
}

@Composable
fun LabelValue(label: String, value: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth()) {
        Text(label, style = Lg.type.body, color = Lg.colors.inkMuted, modifier = Modifier.weight(1f))
        Text(value, style = Lg.type.bodyStrong, color = Lg.colors.ink, textAlign = TextAlign.End)
    }
}
