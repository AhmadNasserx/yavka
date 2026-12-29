package app.legenda.feature.session

import androidx.compose.runtime.Composable
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

/**
 * A grid of cells given in row order. Each column has one width for every row and each row one height for
 * all its cells. Columns are sized to their content between a floor and a cap, so long text wraps. When the
 * grid is narrower than [minWidthPx] the extra width is shared between the columns; when it is wider the
 * columns shrink to fit, never below their longest word. Only a grid whose longest words are wider than
 * [minWidthPx] keeps its width, and the caller scrolls it.
 */
@Composable
internal fun TableLayout(columns: Int, minWidthPx: Int, content: @Composable () -> Unit) {
    Layout(content = content) { measurables, _ ->
        if (columns <= 0 || measurables.isEmpty()) return@Layout layout(0, 0) {}
        val capPx = 180.dp.roundToPx()
        val floorPx = 88.dp.roundToPx()
        val rows = measurables.size / columns

        val natural = IntArray(columns) { floorPx }
        val minimum = IntArray(columns)
        measurables.forEachIndexed { index, measurable ->
            val column = index % columns
            natural[column] = max(natural[column], min(capPx, measurable.maxIntrinsicWidth(Constraints.Infinity)))
            minimum[column] = max(minimum[column], measurable.minIntrinsicWidth(Constraints.Infinity))
        }
        val widths = tableWidths(natural = natural, minimum = minimum, availablePx = minWidthPx)
        val heights = IntArray(rows) { row ->
            (0 until columns).maxOf { column ->
                measurables[row * columns + column].maxIntrinsicHeight(widths[column])
            }
        }
        val placeables = measurables.mapIndexed { index, measurable ->
            measurable.measure(Constraints.fixed(widths[index % columns], heights[index / columns]))
        }
        layout(widths.sum(), heights.sum()) {
            var y = 0
            for (row in 0 until rows) {
                var x = 0
                for (column in 0 until columns) {
                    placeables[row * columns + column].place(x, y)
                    x += widths[column]
                }
                y += heights[row]
            }
        }
    }
}

/**
 * Column widths for a table with [natural] widths and [minimum] widths per column. A column is never narrower
 * than its minimum. When the table is narrower than [availablePx] the extra width is shared out evenly, the
 * remainder going to the last column. When it is wider the shortage is taken from each column in proportion to
 * its slack (natural minus minimum), rounding so the widths sum exactly to [availablePx]. When the minimums
 * alone are wider than [availablePx] the widths are the minimums.
 */
internal fun tableWidths(natural: IntArray, minimum: IntArray, availablePx: Int): IntArray {
    require(natural.size == minimum.size)
    val base = IntArray(natural.size) { max(natural[it], minimum[it]) }
    val baseSum = base.sum()
    if (baseSum <= availablePx) {
        val extra = availablePx - baseSum
        return IntArray(base.size) { column ->
            base[column] + extra / base.size + if (column == base.lastIndex) extra % base.size else 0
        }
    }
    val minimumSum = minimum.sum()
    if (minimumSum >= availablePx) return minimum.copyOf()

    val shortage = baseSum - availablePx
    val slackSum = baseSum - minimumSum
    val slack = IntArray(base.size) { base[it] - minimum[it] }
    val shrink = IntArray(base.size) { (shortage.toLong() * slack[it] / slackSum).toInt() }
    var remaining = shortage - shrink.sum()
    val byRemainder = base.indices.sortedByDescending { shortage.toLong() * slack[it] % slackSum }
    while (remaining > 0) {
        for (column in byRemainder) {
            if (remaining == 0) break
            if (shrink[column] < slack[column]) {
                shrink[column]++
                remaining--
            }
        }
    }
    return IntArray(base.size) { base[it] - shrink[it] }
}
