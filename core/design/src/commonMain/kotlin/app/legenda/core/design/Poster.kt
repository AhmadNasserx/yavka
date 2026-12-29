package app.legenda.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Background print of a [Poster], one tone away from its ground; gold on black. */
enum class PosterPattern { RAYS, STRIPES, DOTS, NONE }

private const val DarkSaturation = 0.8f
private const val DarkValue = 0.46f
private const val PatternMix = 0.11f
private const val GoldOnBlackMix = 0.2f
private const val BlackGround = 0.03f
private const val NeutralSaturation = 0.15f
private val BlackGroundDark = Color(0xFF29292D)
private const val PatternMixBright = 0.32f
private const val BrightGround = 0.35f
private const val RayPairs = 11
private val PosterInk = Color(0xFF17171A)
private val PosterPaper = Color(0xFFF7F7F5)
private val PosterPaperDark = Color(0xFFF1F1EE)

/**
 * A full strength ink as a large ground. The dark theme uses a deep, saturated version of it: big
 * fields neither glare nor turn to mud.
 */
@Composable
fun posterGround(ink: Color): Color {
    if (!Lg.colors.isDark) return ink
    return remember(ink) {
        val hsv = colorToHsv(ink.toArgb())
        if (hsv[1] < NeutralSaturation) return@remember BlackGroundDark
        Color.hsv(hsv[0], maxOf(hsv[1], DarkSaturation), minOf(hsv[2], DarkValue))
    }
}

/** Hue in degrees (0 to 360), then saturation and value (0 to 1), of an ARGB colour. Alpha is ignored. */
internal fun colorToHsv(argb: Int): FloatArray {
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val saturation = if (max != 0f) delta / max else 0f
    var hue = 0f
    if (saturation != 0f) {
        hue = if (max == r) {
            (g - b) / delta
        } else if (max == g) {
            2f + (b - r) / delta
        } else {
            4f + (r - g) / delta
        }
        hue *= 60f
        if (hue < 0f) hue += 360f
    }
    return floatArrayOf(hue, saturation, max)
}

/** Readable text colour on a poster [ground]. */
@Composable
fun onPoster(ground: Color): Color = when {
    ground.luminance() > BrightGround -> PosterInk
    Lg.colors.isDark -> PosterPaperDark
    else -> PosterPaper
}

/**
 * A field of flat ink with a printed pattern: the large colour surface of a screen or panel.
 * Pass a plain palette colour as [ink]; the dark theme tones it down. Content gets the matching text
 * colour through LocalContentColor and has to ask for it when a text style needs an explicit colour.
 * [rayCentre] places the origin of the rays as fractions of the width and height.
 */
@Composable
fun Poster(
    ink: Color,
    modifier: Modifier = Modifier,
    pattern: PosterPattern = PosterPattern.RAYS,
    rayCentre: Offset = Offset(0.5f, 0.6f),
    content: @Composable BoxScope.() -> Unit,
) {
    val ground = posterGround(ink)
    val on = onPoster(ground)
    val bright = ground.luminance() > BrightGround
    val print = when {
        bright -> lerp(ground, PosterPaper, PatternMixBright)
        ground.luminance() < BlackGround -> lerp(ground, Lg.colors.mustard, GoldOnBlackMix)
        else -> lerp(ground, on, PatternMix)
    }
    Box(
        modifier = modifier
            .background(ground)
            .drawWithCache {
                val path = patternOf(pattern, size, rayCentre, density)
                onDrawBehind { clipRect { drawPath(path, print) } }
            },
    ) {
        CompositionLocalProvider(LocalContentColor provides on) { content() }
    }
}

private fun patternOf(pattern: PosterPattern, size: Size, centre: Offset, density: Float): Path {
    val path = Path()
    when (pattern) {
        PosterPattern.RAYS -> {
            val origin = Offset(size.width * centre.x, size.height * centre.y)
            val reach = 2f * hypot(size.width, size.height)
            val step = PI.toFloat() / RayPairs
            for (k in 0 until RayPairs) {
                val from = 2 * k * step - step / 2f
                path.moveTo(origin.x, origin.y)
                path.lineTo(origin.x + reach * cos(from), origin.y + reach * sin(from))
                path.lineTo(origin.x + reach * cos(from + step), origin.y + reach * sin(from + step))
                path.close()
            }
        }
        PosterPattern.STRIPES -> {
            val stripe = 10f * density
            var y = stripe
            while (y < size.height) {
                path.addRect(Rect(0f, y, size.width, y + stripe))
                y += stripe * 2.4f
            }
        }
        PosterPattern.DOTS -> {
            val cell = 18f * density
            var row = 0
            var y = cell / 2f
            while (y < size.height + cell) {
                var x = if (row % 2 == 0) cell / 2f else cell
                while (x < size.width + cell) {
                    path.addOval(Rect(Offset(x, y), 3f * density))
                    x += cell
                }
                y += cell * 0.8f
                row++
            }
        }
        PosterPattern.NONE -> Unit
    }
    return path
}

/** Voron on a paper disc with a printed rim, for use on a coloured [Poster]. */
@Composable
fun VoronMedallion(
    mood: VoronMood,
    size: Dp,
    modifier: Modifier = Modifier,
    rim: Color = Lg.colors.mustard,
    interactive: Boolean = true,
) {
    Box(
        modifier = modifier
            .size(size)
            .background(rim, CircleShape)
            .padding(size * 0.03f)
            .background(Lg.colors.surface, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Voron(mood = mood, modifier = Modifier.size(size * 0.76f), interactive = interactive)
    }
}

/** Voron beside a paper panel with a tail pointing at him. [content] is what he says, usually one Text. */
@Composable
fun VoronSays(
    mood: VoronMood,
    modifier: Modifier = Modifier,
    voronSize: Dp = 84.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val paper = Lg.colors.raised
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Voron(mood = mood, modifier = Modifier.size(voronSize))
        CompositionLocalProvider(LocalContentColor provides Lg.colors.ink) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp)
                    .drawBehind {
                        val tail = 12.dp.toPx()
                        val half = 8.dp.toPx()
                        val middle = size.height / 2f
                        val path = Path().apply {
                            moveTo(1f, middle - half)
                            lineTo(-tail, middle + half * 0.4f)
                            lineTo(1f, middle + half)
                            close()
                        }
                        drawPath(path, paper)
                    }
                    .background(paper, Lg.shape.medium)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                content = content,
            )
        }
    }
}

/** A rubber stamp: tilted poster type in a double frame. For results such as "Earned" or "New best". */
@Composable
fun StampMark(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Lg.colors.red,
    tilt: Float = -7f,
    backing: Color = Color.Transparent,
) {
    Box(
        modifier = modifier
            .rotate(tilt)
            .background(backing, Lg.shape.small)
            .border(2.5.dp, color, Lg.shape.small)
            .padding(5.dp)
            .border(1.dp, color, Lg.shape.small)
            .padding(horizontal = 10.dp, vertical = 3.dp),
    ) {
        Text(text = text, style = Lg.type.title.copy(fontSize = Lg.type.heading.fontSize), color = color)
    }
}

/** Paper sheet that overlaps the lower edge of the [Poster] above it by [overlap]. */
@Composable
fun PosterSheet(
    modifier: Modifier = Modifier,
    overlap: Dp = 20.dp,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .offset(y = -overlap)
            .fillMaxWidth()
            .background(Lg.colors.surface, Lg.shape.medium)
            .padding(padding),
        content = content,
    )
}
