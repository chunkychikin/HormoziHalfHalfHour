package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.CategoryId
import app.halfhalfhour.tracker.model.TimeBlock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/** One slice of the category donut. [startFraction] and [fraction] are shares of the full circle. */
data class DonutSlice(val category: Category, val hours: Double, val startFraction: Double, val fraction: Double)

/** [heightFraction] is this segment's height relative to the tallest bar of the week. */
data class BarSegment(val category: Category, val hours: Double, val heightFraction: Double)

/** One day's stacked bar. [heightFraction] is the bar's height relative to the tallest bar of the week. */
data class DayBar(val date: LocalDate, val totalHours: Double, val heightFraction: Double, val segments: List<BarSegment>)

/** [fractions] are the weekly hours relative to the chart's highest point (0 when nothing is logged). */
data class TrendSeries(val category: Category, val hours: List<Double>, val fractions: List<Double>)

/** Line chart data: one series per category, one point per week. [maxHours] scales the y axis. */
data class TrendChart(val weeks: List<LocalDate>, val series: List<TrendSeries>, val maxHours: Double)

/** Shapes for the dashboard charts, computed from a [WeekSummary]. The screens only draw them. */
object DashboardModels {

    /** Mondays from the first logged week to the current week, newest first (DASH-01). */
    fun weeks(blocks: List<TimeBlock>, today: LocalDate): List<LocalDate> {
        val current = TimeMath.weekStartOf(today)
        val first = blocks.minOfOrNull { it.localDate }?.let { TimeMath.weekStartOf(it) }?.coerceAtMost(current) ?: current
        val list = mutableListOf<LocalDate>()
        var week = current
        while (week >= first) {
            list += week
            week = week.minus(TimeMath.DAYS_PER_WEEK, DateTimeUnit.DAY)
        }
        return list
    }

    fun previousWeek(weekStart: LocalDate): LocalDate = weekStart.minus(TimeMath.DAYS_PER_WEEK, DateTimeUnit.DAY)

    /** Slices for categories with time logged, in category order (DASH-03). Empty when nothing is logged. */
    fun donut(summary: WeekSummary): List<DonutSlice> {
        if (summary.totalHours <= 0.0) return emptyList()
        var start = 0.0
        return summary.categoryRows.filter { it.totalHours > 0.0 }.map { row ->
            val fraction = row.totalHours / summary.totalHours
            DonutSlice(row.category, row.totalHours, start, fraction).also { start += fraction }
        }
    }

    /** A stacked bar per day of the week; categories with no time that day are left out (DASH-04). */
    fun dayBars(summary: WeekSummary): List<DayBar> {
        val tallest = summary.dayTotals.maxOrNull() ?: 0.0
        return TimeMath.weekDays(summary.weekStart).mapIndexed { d, date ->
            val total = summary.dayTotals[d]
            DayBar(
                date = date,
                totalHours = total,
                heightFraction = if (tallest > 0.0) total / tallest else 0.0,
                segments = summary.categoryRows.filter { it.hoursByDay[d] > 0.0 }.map {
                    BarSegment(it.category, it.hoursByDay[d], it.hoursByDay[d] / tallest)
                },
            )
        }
    }

    /** A line per category over [points], oldest week first (DASH-06). */
    fun trend(points: List<TrendPoint>, categories: List<Category>): TrendChart {
        val ordered = points.sortedBy { it.weekStart }
        val hours = categories.sortedBy { it.priority }.map { c -> c to ordered.map { it.hoursByCategory[c.id] ?: 0.0 } }
        val max = hours.flatMap { it.second }.maxOrNull() ?: 0.0
        val series = hours.map { (c, h) -> TrendSeries(c, h, h.map { if (max > 0.0) it / max else 0.0 }) }
        return TrendChart(ordered.map { it.weekStart }, series, max)
    }

    /** Deltas keyed by category, for showing beside each category row (DASH-05). */
    fun deltasByCategory(current: WeekSummary, previous: WeekSummary): Map<CategoryId, CategoryDelta> =
        Comparison.deltas(current, previous).associateBy { it.categoryId }
}
