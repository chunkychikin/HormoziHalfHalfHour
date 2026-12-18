package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.TimeBlock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/** One wall-clock row of the week grid with a cell per day. */
data class WeekGridRow(val startMinute: Int, val cells: List<TimelineRow?>) {
    val label: String get() = TimeMath.minuteLabel(startMinute)
    val isHourStart: Boolean get() = startMinute % 60 == 0

}

data class WeekGrid(val days: List<LocalDate>, val rows: List<WeekGridRow>) {
    /** Every real slot of day [dayIndex], top to bottom. */
    fun column(dayIndex: Int): List<TimelineRow> = rows.mapNotNull { it.cells[dayIndex] }
}

object WeekGridBuilder {
    private const val MINUTES_PER_CALENDAR_DAY = 24 * 60

    /**
     * Rows follow the wall clock (00:00 to the last slot). On a daylight-saving start day the
     * skipped hour's cells are null; on an end day the grid shows the first of the repeated
     * slots (the day view shows both).
     */
    fun build(
        weekStart: LocalDate,
        tz: TimeZone,
        slotMinutes: Int,
        blocks: List<TimeBlock>,
        actions: List<Action>,
        categories: List<Category>,
        now: Instant,
    ): WeekGrid {
        val days = TimeMath.weekDays(weekStart)
        val perDay = days.map { day ->
            DayTimeline.build(day, tz, slotMinutes, blocks, actions, categories, now)
                .groupBy { it.slot.startMinute }
                .mapValues { it.value.first() }
        }
        val rows = (0 until MINUTES_PER_CALENDAR_DAY step slotMinutes).map { minute ->
            WeekGridRow(minute, perDay.map { it[minute] })
        }
        return WeekGrid(days, rows)
    }

    /** Up to [max] characters of the action name, for a run-start cell. */
    fun shortLabel(name: String, max: Int = 4): String = name.filter { !it.isWhitespace() && it != '/' }.take(max)
}
