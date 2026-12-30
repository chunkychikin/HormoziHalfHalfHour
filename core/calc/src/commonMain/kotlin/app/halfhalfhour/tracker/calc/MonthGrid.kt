package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.TimeBlock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * One day of the month view, drawn as a small pie. [sizeFraction] is its diameter relative to a
 * fully logged day, so the area grows with the time logged.
 */
data class MonthDay(
    val date: LocalDate,
    val inMonth: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean,
    val hours: Double,
    val sizeFraction: Double,
    val slices: List<PieSlice>,
)

/** The month as a calendar, Monday first (LOG-14). */
object MonthGridBuilder {
    fun monthStart(date: LocalDate): LocalDate = LocalDate(date.year, date.month, 1)

    fun build(
        month: LocalDate,
        tz: TimeZone,
        blocks: List<TimeBlock>,
        actions: List<Action>,
        categories: List<Category>,
        now: Instant,
    ): List<List<MonthDay>> {
        val first = monthStart(month)
        val last = first.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
        val today = now.toLocalDateTime(tz).date
        val categoryOf = actions.associate { it.id to it.categoryId }
        val ordered = categories.sortedBy { it.priority }
        val byDate = blocks.groupBy { it.localDate }

        fun day(date: LocalDate): MonthDay {
            val minutes = byDate[date].orEmpty().groupBy { categoryOf[it.actionId] }.mapValues { (_, b) -> b.sumOf { it.durationMinutes } }
            val hours = ordered.mapNotNull { c -> minutes[c.id]?.let { c to it / MINUTES_PER_HOUR } }
            val total = hours.sumOf { it.second }
            val dayHours = TimeMath.dayLength(date, tz) / 1.hours
            return MonthDay(
                date = date,
                inMonth = date.month == first.month,
                isToday = date == today,
                isFuture = date > today,
                hours = total,
                sizeFraction = sqrt((total / dayHours).coerceAtMost(1.0)),
                slices = DashboardModels.slices(hours),
            )
        }

        val weeks = mutableListOf<List<MonthDay>>()
        var week = TimeMath.weekStartOf(first)
        while (week <= last) {
            weeks += TimeMath.weekDays(week).map(::day)
            week = week.plus(TimeMath.DAYS_PER_WEEK, DateTimeUnit.DAY)
        }
        return weeks
    }

    private const val MINUTES_PER_HOUR = 60.0
}
