package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.CategoryId
import app.halfhalfhour.tracker.model.TimeBlock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/** One bar of the category split. [lengthFraction] is relative to the longest bar. */
data class CategoryBar(val category: Category, val hours: Double, val pctOfLogged: Double, val lengthFraction: Double)

/** Where the week went: bars for categories with time logged, biggest first, and the rest by name. */
data class CategorySplit(val bars: List<CategoryBar>, val empty: List<Category>)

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

    /** Categories by hours, biggest first, ties in category order; those with no time are listed apart (DASH-03). */
    fun categorySplit(summary: WeekSummary): CategorySplit {
        val (logged, empty) = summary.categoryRows.partition { it.totalHours > 0.0 }
        val longest = logged.maxOfOrNull { it.totalHours } ?: 0.0
        return CategorySplit(
            bars = logged.sortedByDescending { it.totalHours }
                .map { CategoryBar(it.category, it.totalHours, it.pctOfLogged, it.totalHours / longest) },
            empty = empty.map { it.category },
        )
    }

    /** Change in leak hours since [previous], or null when nothing was logged then (DASH-08). */
    fun leakDelta(current: WeekSummary, previous: WeekSummary): Double? =
        if (previous.totalHours > 0.0) current.leakHours - previous.leakHours else null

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
