package app.legenda.feature.session

import androidx.compose.runtime.Composable
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

/**
 * A grid of cells given in row order. Each column has one width for every row and each row one height for
 * all its cells. Columns are sized to their content up to a cap, so long text wraps; when the grid is
 * narrower than [minWidthPx] the extra width is shared between the columns. Wider grids keep their width
 * and the caller scrolls them.
 */
@Composable
internal fun TableLayout(columns: Int, minWidthPx: Int, content: @Composable () -> Unit) {
    Layout(content = content) { measurables, _ ->
        if (columns <= 0 || measurables.isEmpty()) return@Layout layout(0, 0) {}
        val capPx = 180.dp.roundToPx()
        val floorPx = 88.dp.roundToPx()
        val rows = measurables.size / columns

        val natural = IntArray(columns) { floorPx }
        measurables.forEachIndexed { index, measurable ->
            val column = index % columns
            natural[column] = max(natural[column], min(capPx, measurable.maxIntrinsicWidth(Constraints.Infinity)))
        }
        val extra = max(0, minWidthPx - natural.sum())
        val widths = IntArray(columns) { column ->
            natural[column] + extra / columns + if (column == columns - 1) extra % columns else 0
        }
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
