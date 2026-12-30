package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.CategoryId
import app.halfhalfhour.tracker.model.TimeBlock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Change from the previous week for one category. */
data class CategoryDelta(
    val categoryId: CategoryId,
    val hoursDelta: Double,
    /** Change in share of logged time, in percentage points. */
    val pctPointsOfLoggedDelta: Double,
)

data class TrendPoint(val weekStart: LocalDate, val hoursByCategory: Map<CategoryId, Double>)

object Comparison {
    private const val PERCENT = 100.0

    fun deltas(current: WeekSummary, previous: WeekSummary): List<CategoryDelta> {
        val prev = previous.categoryRows.associateBy { it.category.id }
        val ids = (current.categoryRows.map { it.category.id } + prev.keys).distinct()
        val cur = current.categoryRows.associateBy { it.category.id }
        return ids.map { id ->
            val c = cur[id]
            val p = prev[id]
            CategoryDelta(
                categoryId = id,
                hoursDelta = (c?.totalHours ?: 0.0) - (p?.totalHours ?: 0.0),
                pctPointsOfLoggedDelta = ((c?.pctOfLogged ?: 0.0) - (p?.pctOfLogged ?: 0.0)) * PERCENT,
            )
        }
    }

    /**
     * The week before [weekStart], cut off at the same point as [now], so a week in progress is
     * compared like with like. A finished week is compared with the whole week before it.
     */
    fun samePointLastWeek(
        weekStart: LocalDate,
        blocks: List<TimeBlock>,
        categories: List<Category>,
        actions: List<Action>,
        now: Instant,
        tz: TimeZone,
    ): WeekSummary {
        val local = now.toLocalDateTime(tz)
        val cutoff = if (TimeMath.weekStartOf(local.date) == weekStart) {
            LocalDateTime(local.date.minus(TimeMath.DAYS_PER_WEEK, DateTimeUnit.DAY), local.time).toInstant(tz)
        } else {
            TimeMath.dayStart(weekStart, tz)
        }
        val previous = weekStart.minus(TimeMath.DAYS_PER_WEEK, DateTimeUnit.DAY)
        return WeekSummaryCalculator.summarize(previous, blocks.filter { it.startInstant < cutoff }, categories, actions, cutoff, tz)
    }

    /** Category hours for every week from [firstWeek] to [lastWeek] inclusive (both Mondays). */
    fun trend(
        firstWeek: LocalDate,
        lastWeek: LocalDate,
        blocks: List<TimeBlock>,
        categories: List<Category>,
        actions: List<Action>,
        tz: TimeZone,
    ): List<TrendPoint> {
        val points = mutableListOf<TrendPoint>()
        var week = firstWeek
        while (week <= lastWeek) {
            val end = week.plus(TimeMath.DAYS_PER_WEEK, DateTimeUnit.DAY)
            val summary = WeekSummaryCalculator.summarize(
                week, blocks, categories, actions, TimeMath.dayStart(end, tz), tz,
            )
            points += TrendPoint(week, summary.categoryRows.associate { it.category.id to it.totalHours })
            week = end
        }
        return points
    }

}
