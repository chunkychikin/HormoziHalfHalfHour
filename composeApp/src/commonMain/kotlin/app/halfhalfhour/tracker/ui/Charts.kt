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
import androidx.compose.ui.unit.dp
import app.halfhalfhour.tracker.calc.CategoryColors
import app.halfhalfhour.tracker.calc.ChartPalette
import app.halfhalfhour.tracker.calc.DayBar
import app.halfhalfhour.tracker.calc.MonthDay
import app.halfhalfhour.tracker.calc.PieSlice
import app.halfhalfhour.tracker.calc.TrendChart
import app.halfhalfhour.tracker.model.Category

private const val FULL_CIRCLE = 360f
private const val TOP = -90f
private const val RING_THICKNESS = 0.2f
private const val RING_GAP_DEGREES = 2f

/** A category's colour for dots and chart marks in the current theme (3:1 against the background). */
@Composable
fun chartColor(category: Category): Color = chartColor(CategoryColors.chart(category.colorHex))

@Composable
fun chartColor(palette: ChartPalette): Color = hexColor(if (isSystemInDarkTheme()) palette.dark else palette.light)

/** The week's split as a ring (DASH-03), starting at the top and going clockwise. */
@Composable
fun SplitRing(slices: List<PieSlice>, modifier: Modifier) {
    val colors = slices.map { chartColor(it.category) }
    Canvas(modifier) {
        val stroke = size.minDimension * RING_THICKNESS
        // A small gap between slices, so neighbours are told apart by more than colour.
        val gap = if (slices.size > 1) RING_GAP_DEGREES else 0f
        slices.forEachIndexed { i, s ->
            drawArc(
                colors[i],
                startAngle = TOP + s.startFraction.toFloat() * FULL_CIRCLE,
                sweepAngle = (s.share.toFloat() * FULL_CIRCLE - gap).coerceAtLeast(1f),
                useCenter = false,
                topLeft = Offset(stroke / 2, stroke / 2),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(stroke),
            )
        }
    }
}

/** A day's split as a small pie, centred and sized by the time logged (LOG-14). */
@Composable
fun DayDot(day: MonthDay, modifier: Modifier) {
    val colors = day.slices.map { chartColor(it.category) }
    Canvas(modifier) {
        val d = size.minDimension * day.sizeFraction.toFloat()
        day.slices.forEachIndexed { i, s ->
            drawArc(
                colors[i],
                startAngle = TOP + s.startFraction.toFloat() * FULL_CIRCLE,
                sweepAngle = s.share.toFloat() * FULL_CIRCLE,
                useCenter = true,
                topLeft = Offset((size.width - d) / 2, (size.height - d) / 2),
                size = Size(d, d),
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
            val gap = if (i > 0) minOf(2.dp.toPx(), h / 2) else 0f
            drawRect(colors[i], topLeft = Offset(0f, bottom - h), size = Size(size.width, h - gap))
            bottom -= h
        }
    }
}

/** A line per category across weeks (DASH-06). */
@Composable
fun TrendLines(chart: TrendChart, grid: Color, modifier: Modifier) {
    val colors = chart.series.map { chartColor(it.category) }
    Canvas(modifier) {
        drawLine(grid, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
        val n = chart.weeks.size
        if (n == 0) return@Canvas
        val step = if (n > 1) size.width / (n - 1) else 0f
        chart.series.forEachIndexed { si, series ->
            val path = Path()
            series.fractions.forEachIndexed { i, f ->
                val x = if (n > 1) i * step else size.width / 2
                val y = size.height * (1f - f.toFloat())
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                drawCircle(colors[si], radius = 4.dp.toPx(), center = Offset(x, y))
            }
            drawPath(path, colors[si], style = Stroke(width = 2.dp.toPx()))
        }
    }
}
