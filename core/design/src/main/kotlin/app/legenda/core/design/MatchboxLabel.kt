package app.legenda.core.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/**
 * A matchbox label for [unitId]: a framed print with a background pattern, a medallion holding
 * the motif, the course place on a corner tab and the Russian [title] in a bottom band. A locked
 * label is a pale proof of the same print with a lock in the band.
 */
@Composable
fun MatchboxLabel(
    unitId: String,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
    title: String? = null,
) {
    val layout = remember(unitId) { MatchboxPlan.layoutOf(unitId) }
    val colors = Lg.colors
    val measurer = rememberTextMeasurer()
    val posterStyle = Lg.type.poster
    val style = LabelStyle(
        locked = locked,
        paper = Prints[layout.inkPair].paper,
        inkA = Prints[layout.inkPair].first,
        inkB = Prints[layout.inkPair].second,
        surface = colors.surface,
        line = colors.line,
        muted = colors.inkMuted,
    )
    val description = if (locked) {
        "Matchbox label ${layout.place}, locked"
    } else {
        "Matchbox label ${layout.place}"
    }
    Box(
        modifier = modifier
            .width(DEFAULT_LABEL_WIDTH)
            .aspectRatio(LABEL_ASPECT)
            .semantics { contentDescription = description }
            .drawWithCache {
                val geometry = LabelGeometry(size.width, size.height)
                val numberColour = if (locked) style.muted else style.paper
                val number = measurer.measure(
                    text = layout.place.toString(),
                    style = posterStyle.copy(
                        fontSize = (geometry.width * NUMBER_SIZE_RATIO / density).sp,
                        color = numberColour,
                    ),
                )
                val titleText = title.orEmpty().replace(STRESS_MARK, "")
                val titleLayout = if (!locked && title != null && size.width >= 90.dp.toPx()) {
                    fitTitle(measurer, titleText, posterStyle.copy(color = style.paper), geometry, density)
                } else {
                    null
                }
                val pattern = if (locked) null else patternPath(layout.pattern, geometry)
                val patternColour = lerp(
                    style.inkB,
                    style.paper,
                    if (layout.pattern == PLAIN_PATTERN) PLAIN_TINT else PATTERN_TINT,
                )
                onDrawBehind {
                    drawLabel(
                        motif = layout.motif,
                        geometry = geometry,
                        style = style,
                        number = number,
                        title = titleLayout,
                        pattern = pattern,
                        patternColour = patternColour,
                    )
                }
            },
    )
}

private val DEFAULT_LABEL_WIDTH = 72.dp
private const val LABEL_ASPECT = 0.75f
private const val NUMBER_SIZE_RATIO = 0.13f
private const val STRESS_MARK = "\u0301"
private const val PLAIN_PATTERN = 3
private const val PATTERN_TINT = 0.82f
private const val PLAIN_TINT = 0.9f
private const val MARGIN_RATIO = 0.055f
private const val GAP_RATIO = 0.03f
private const val FRAME_RATIO = 0.012f
private const val BAND_TOP_RATIO = 0.76f
private const val MEDALLION_RATIO = 0.40f
private const val MOTIF_WIDTH_RATIO = 0.70f
private const val TAB_WIDTH_RATIO = 0.24f
private const val TAB_HEIGHT_RATIO = 0.20f
private const val LOCK_RATIO = 0.17f
private const val PROOF_MIX = 0.5f
private const val PROOF_MIX_SECOND = 0.7f
private const val MOTIF_UNITS = 100f
private const val LOCK_UNITS = 24f
private const val RAY_COUNT = 12
private const val GRID_COLUMNS = 8
private const val GRID_ROWS = 10
private const val TITLE_PADDING_RATIO = 0.04f
private const val TITLE_LARGEST_RATIO = 0.11f
private const val TITLE_SMALLEST_RATIO = 0.055f
private const val TITLE_SHRINK_STEP = 0.92f
private val TWO_PI = 2f * kotlin.math.PI.toFloat()

private val PRINT_PAPER = Color(0xFFF7F7F5)
private val PRINT_INK = Color(0xFF17171A)
private val PRINT_RED = Color(0xFFCB351D)
private val PRINT_MUSTARD = Color(0xFFF2B51D)

/** Paper and inks of one print: [first] for frame, motif and band, [second] for trim and pattern. */
private class PrintInks(val paper: Color, val first: Color, val second: Color)

/** The prints indexed by [MatchboxLayout.inkPair]. Black, red and gold, on paper or on a solid ground. */
private val Prints = listOf(
    PrintInks(PRINT_PAPER, PRINT_INK, PRINT_RED),
    PrintInks(PRINT_MUSTARD, PRINT_INK, PRINT_RED),
    PrintInks(PRINT_PAPER, PRINT_RED, PRINT_MUSTARD),
    PrintInks(PRINT_INK, PRINT_MUSTARD, PRINT_RED),
    PrintInks(PRINT_PAPER, PRINT_RED, PRINT_INK),
    PrintInks(PRINT_RED, PRINT_PAPER, PRINT_MUSTARD),
)

private class LabelStyle(
    val locked: Boolean,
    val paper: Color,
    val inkA: Color,
    val inkB: Color,
    val surface: Color,
    val line: Color,
    val muted: Color,
) {
    private val proofInk = if (inkB == PRINT_INK) inkA else inkB

    /** Motif colours of a label that is not earned yet: a coloured ink mixed far into the paper. */
    fun proof(role: MotifRole): Color = when (role) {
        MotifRole.PRIMARY -> lerp(proofInk, surface, PROOF_MIX)
        MotifRole.SECONDARY -> lerp(proofInk, surface, PROOF_MIX_SECOND)
        MotifRole.PAPER -> surface
    }
}

private class LabelGeometry(val width: Float, val height: Float) {
    val margin = width * MARGIN_RATIO
    val frame = width * FRAME_RATIO
    val gap = width * GAP_RATIO
    val inset = margin + gap + frame
    val left = inset
    val top = inset
    val right = width - inset
    val bottom = height - inset
    val bandTop = height * BAND_TOP_RATIO
    val centreX = width / 2f
    val centreY = (top + bandTop) / 2f
    val innerWidth = right - left
    val tabWidth = width * TAB_WIDTH_RATIO
    val tabHeight = width * TAB_HEIGHT_RATIO
}

private fun fitTitle(
    measurer: TextMeasurer,
    text: String,
    style: TextStyle,
    geometry: LabelGeometry,
    density: Float,
): TextLayoutResult {
    val maxWidth = (geometry.innerWidth - geometry.width * TITLE_PADDING_RATIO * 2).toInt()
    val smallest = geometry.width * TITLE_SMALLEST_RATIO
    var size = geometry.width * TITLE_LARGEST_RATIO
    while (size >= smallest) {
        val layout = measurer.measure(
            text = text,
            style = style.copy(fontSize = (size / density).sp),
            maxLines = 1,
            overflow = TextOverflow.Clip,
            softWrap = false,
            constraints = Constraints(maxWidth = maxWidth),
        )
        if (!layout.didOverflowWidth) return layout
        size *= TITLE_SHRINK_STEP
    }
    return measurer.measure(
        text = text,
        style = style.copy(fontSize = (smallest / density).sp),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        constraints = Constraints(maxWidth = maxWidth),
    )
}

private fun patternPath(pattern: Int, geometry: LabelGeometry): Path {
    val path = Path()
    val w = geometry.width
    when (pattern) {
        0 -> {
            val reach = geometry.height * 1.5f
            for (k in 0 until RAY_COUNT step 2) {
                val a0 = TWO_PI * k / RAY_COUNT
                val a1 = TWO_PI * (k + 1) / RAY_COUNT
                path.moveTo(geometry.centreX, geometry.centreY)
                path.lineTo(geometry.centreX + reach * cos(a0), geometry.centreY + reach * sin(a0))
                path.lineTo(geometry.centreX + reach * cos(a1), geometry.centreY + reach * sin(a1))
                path.close()
            }
        }
        1 -> {
            var y = geometry.top + w * 0.06f
            while (y < geometry.bandTop) {
                path.addRect(Rect(geometry.left, y, geometry.right, y + w * 0.05f))
                y += w * 0.12f
            }
        }
        2 -> {
            val cellWidth = geometry.innerWidth / GRID_COLUMNS
            val cellHeight = (geometry.bandTop - geometry.top) / GRID_ROWS
            for (column in 0 until GRID_COLUMNS) {
                for (row in 0 until GRID_ROWS) {
                    val centre = Offset(
                        geometry.left + (column + 0.5f) * cellWidth,
                        geometry.top + (row + 0.5f) * cellHeight,
                    )
                    path.addOval(Rect(centre, w * 0.018f))
                }
            }
        }
        else -> {
            val mid = (geometry.top + geometry.bandTop) / 2f
            path.addRect(Rect(geometry.left, mid, geometry.right, geometry.bandTop))
        }
    }
    return path
}

private fun DrawScope.drawLabel(
    motif: MatchboxMotif,
    geometry: LabelGeometry,
    style: LabelStyle,
    number: TextLayoutResult,
    title: TextLayoutResult?,
    pattern: Path?,
    patternColour: Color,
) {
    val frameColour = if (style.locked) style.line else style.inkA
    val trimColour = if (style.locked) style.line else style.inkB
    val paper = if (style.locked) style.surface else style.paper

    drawRect(paper)
    if (pattern != null) {
        withTransform({ clipRect(geometry.left, geometry.top, geometry.right, geometry.bandTop) }) {
            drawPath(pattern, patternColour)
        }
    }
    drawFrame(geometry, geometry.margin, frameColour)
    drawFrame(geometry, geometry.margin + geometry.gap, trimColour)

    val medallion = geometry.innerWidth * MEDALLION_RATIO
    drawCircle(paper, radius = medallion, center = Offset(geometry.centreX, geometry.centreY))
    drawCircle(
        color = trimColour,
        radius = medallion,
        center = Offset(geometry.centreX, geometry.centreY),
        style = Stroke(width = geometry.frame),
    )

    val motifScale = MOTIF_WIDTH_RATIO * geometry.innerWidth / MOTIF_UNITS
    withTransform({
        translate(
            geometry.centreX - MOTIF_UNITS / 2f * motifScale,
            geometry.centreY - MOTIF_UNITS / 2f * motifScale,
        )
        scale(motifScale, motifScale, Offset.Zero)
    }) {
        for ((role, path) in motif.paths) {
            val colour = when {
                style.locked -> style.proof(role)
                role == MotifRole.PRIMARY -> style.inkA
                role == MotifRole.SECONDARY -> style.inkB
                else -> style.paper
            }
            drawPath(path, colour)
        }
    }

    val numberTopLeft = Offset(
        geometry.left + (geometry.tabWidth - number.size.width) / 2f,
        geometry.top + (geometry.tabHeight - number.size.height) / 2f,
    )
    if (!style.locked) {
        drawRect(
            color = style.inkA,
            topLeft = Offset(geometry.left, geometry.top),
            size = Size(geometry.tabWidth, geometry.tabHeight),
        )
    }
    drawText(textLayoutResult = number, topLeft = numberTopLeft)

    val bandHeight = geometry.bottom - geometry.bandTop
    drawRect(
        color = if (style.locked) style.line else style.inkA,
        topLeft = Offset(geometry.left, geometry.bandTop),
        size = Size(geometry.innerWidth, bandHeight),
    )
    if (style.locked) {
        drawLock(geometry, style)
    } else if (title != null) {
        drawText(
            textLayoutResult = title,
            topLeft = Offset(
                geometry.left + (geometry.innerWidth - title.size.width) / 2f,
                geometry.bandTop + (bandHeight - title.size.height) / 2f,
            ),
        )
    }
}

private fun DrawScope.drawFrame(geometry: LabelGeometry, inset: Float, colour: Color) {
    val half = geometry.frame / 2f
    drawRect(
        color = colour,
        topLeft = Offset(inset + half, inset + half),
        size = Size(geometry.width - 2f * inset - geometry.frame, geometry.height - 2f * inset - geometry.frame),
        style = Stroke(width = geometry.frame),
    )
}

private fun DrawScope.drawLock(geometry: LabelGeometry, style: LabelStyle) {
    val scale = LOCK_RATIO * geometry.width / LOCK_UNITS
    val centre = Offset(geometry.centreX, (geometry.bandTop + geometry.bottom) / 2f)
    withTransform({
        translate(centre.x - LOCK_UNITS / 2f * scale, centre.y - LOCK_UNITS / 2f * scale)
        scale(scale, scale, Offset.Zero)
    }) {
        drawPath(lgIconPath(LgIcon.LOCK), style.muted)
    }
}
