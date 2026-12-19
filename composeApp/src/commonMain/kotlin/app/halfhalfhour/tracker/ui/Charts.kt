package app.halfhalfhour.tracker.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import app.halfhalfhour.tracker.calc.CategoryColors
import app.halfhalfhour.tracker.calc.DayBar
import app.halfhalfhour.tracker.calc.DonutSlice
import app.halfhalfhour.tracker.calc.TrendChart
import app.halfhalfhour.tracker.model.Category

private const val FULL_CIRCLE = 360f
private const val TOP = -90f

/** A category's colour for chart marks in the current theme (3:1 against the background). */
@Composable
fun chartColor(category: Category): Color {
    val p = CategoryColors.chart(category.colorHex)
    return hexColor(if (isSystemInDarkTheme()) p.dark else p.light)
}

/** Category donut (DASH-03). Shapes only; labels live in the legend beside it. */
@Composable
fun DonutChart(slices: List<DonutSlice>, empty: Color, modifier: Modifier) {
    val colors = slices.map { chartColor(it.category) }
    Canvas(modifier) {
        val stroke = size.minDimension * 0.22f
        val inset = stroke / 2
        val arcSize = Size(size.minDimension - stroke, size.minDimension - stroke)
        val topLeft = Offset((size.width - size.minDimension) / 2 + inset, (size.height - size.minDimension) / 2 + inset)
        if (slices.isEmpty()) {
            drawArc(empty, 0f, FULL_CIRCLE, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
        }
        slices.forEachIndexed { i, s ->
            drawArc(
                colors[i],
                startAngle = TOP + s.startFraction.toFloat() * FULL_CIRCLE,
                sweepAngle = s.fraction.toFloat() * FULL_CIRCLE,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke),
            )
        }
    }
}

/** One stacked bar (DASH-04). Segments are drawn bottom up in category order. */
@Composable
fun StackedBar(bar: DayBar, modifier: Modifier) {
    val colors = bar.segments.map { chartColor(it.category) }
    Canvas(modifier) {
        var bottom = size.height
        bar.segments.forEachIndexed { i, seg ->
            val h = seg.heightFraction.toFloat() * size.height
            drawRect(colors[i], topLeft = Offset(0f, bottom - h), size = Size(size.width, h))
            bottom -= h
        }
    }
}

/** A line per category across weeks (DASH-06). */
@Composable
fun TrendLines(chart: TrendChart, grid: Color, modifier: Modifier) {
    val colors = chart.series.map { chartColor(it.category) }
    Canvas(modifier) {
        drawLine(grid, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 2f)
        val n = chart.weeks.size
        if (n == 0) return@Canvas
        val step = if (n > 1) size.width / (n - 1) else 0f
        chart.series.forEachIndexed { si, series ->
            val path = Path()
            series.fractions.forEachIndexed { i, f ->
                val x = if (n > 1) i * step else size.width / 2
                val y = size.height * (1f - f.toFloat())
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                drawCircle(colors[si], radius = 5f, center = Offset(x, y))
            }
            drawPath(path, colors[si], style = Stroke(width = 4f))
        }
    }
}
