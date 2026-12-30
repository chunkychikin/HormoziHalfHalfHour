package app.halfhalfhour.tracker.ui

import app.halfhalfhour.tracker.calc.TimeMath
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Short text for dates and times. Formatting only; no maths. */
object Labels {
    private fun title(name: String) = name.take(3).lowercase().replaceFirstChar { it.uppercase() }

    fun weekday(date: LocalDate): String = title(date.dayOfWeek.name)

    fun day(date: LocalDate): String = "${weekday(date)} ${date.day} ${title(date.month.name)}"

    /** "28 Dec to 3 Jan" for the week starting [weekStart]. */
    fun week(weekStart: LocalDate): String {
        val end = TimeMath.weekDays(weekStart).last()
        return "${weekStart.day} ${title(weekStart.month.name)} to ${end.day} ${title(end.month.name)}"
    }

    fun month(date: LocalDate): String = "${date.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${date.year}"

    fun dayShort(date: LocalDate): String = "${weekday(date)}\n${date.day}"

    fun instant(at: Instant, tz: TimeZone): String {
        val local = at.toLocalDateTime(tz)
        val time = local.time.toString().take(5)
        return "${day(local.date)}, $time"
    }

    fun time(t: kotlinx.datetime.LocalTime): String = t.toString().take(5)

    fun blocks(count: Int): String = if (count == 1) "1 block" else "$count blocks"
}
