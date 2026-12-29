package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.model.ActionId
import app.halfhalfhour.tracker.model.TimeBlock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** A slot on a given day: where a block can be logged. */
data class Slot(
    val localDate: LocalDate,
    val startMinute: Int,
    val durationMinutes: Int,
    val startInstant: Instant,
) {
    /** "HH:mm" start time, for row labels. */
    val label: String get() = TimeMath.minuteLabel(startMinute)

    /** True on the first slot of each hour, where hour labels go. */
    val isHourStart: Boolean get() = startMinute % 60 == 0
}

/** Week, day and slot maths. Days and weeks come from the time zone, never from adding 24 h. */
object TimeMath {
    const val DAYS_PER_WEEK: Int = 7
    private const val MINUTES_PER_HOUR = 60.0

    /** Monday of the week containing [date]. */
    fun weekStartOf(date: LocalDate): LocalDate =
        date.minus(date.dayOfWeek.ordinal - DayOfWeek.MONDAY.ordinal, DateTimeUnit.DAY)

    fun weekDays(weekStart: LocalDate): List<LocalDate> =
        (0 until DAYS_PER_WEEK).map { weekStart.plus(it, DateTimeUnit.DAY) }

    /** "06:15 to 06:30": from the start of [first] to the end of [last] by the wall clock. */
    fun rangeLabel(first: Slot, last: Slot, tz: TimeZone): String {
        val end = (last.startInstant + last.durationMinutes.minutes).toLocalDateTime(tz).time
        return "${first.label} to ${minuteLabel(end.hour * 60 + end.minute)}"
    }

    fun dayStart(date: LocalDate, tz: TimeZone): Instant = date.atStartOfDayIn(tz)

    fun dayLength(date: LocalDate, tz: TimeZone): Duration =
        dayStart(date.plus(1, DateTimeUnit.DAY), tz) - dayStart(date, tz)

    fun weekLength(weekStart: LocalDate, tz: TimeZone): Duration =
        dayStart(weekStart.plus(DAYS_PER_WEEK, DateTimeUnit.DAY), tz) - dayStart(weekStart, tz)

    /** Real hours in the week: 168, or 167/169 when it contains a daylight-saving change. */
    fun weekHours(weekStart: LocalDate, tz: TimeZone): Double =
        weekLength(weekStart, tz).inWholeMinutes / MINUTES_PER_HOUR

    /** Hours from the start of the week to [now], between 0 and the week's length. */
    fun hoursElapsed(weekStart: LocalDate, now: Instant, tz: TimeZone): Double {
        val elapsed = (now - dayStart(weekStart, tz)).coerceIn(Duration.ZERO, weekLength(weekStart, tz))
        return elapsed.inWholeMinutes / MINUTES_PER_HOUR
    }

    /** Every slot on [date], following the clock through any daylight-saving jump. */
    fun slotsFor(date: LocalDate, tz: TimeZone, slotMinutes: Int): List<Slot> {
        require(slotMinutes > 0) { "slotMinutes must be positive" }
        val start = dayStart(date, tz)
        val end = dayStart(date.plus(1, DateTimeUnit.DAY), tz)
        val step = slotMinutes.minutes
        val slots = mutableListOf<Slot>()
        var t = start
        while (t < end) {
            val local = t.toLocalDateTime(tz)
            slots += Slot(date, local.hour * 60 + local.minute, slotMinutes, t)
            t += step
        }
        return slots
    }

    /** The slot that contains [now]. */
    fun currentSlot(now: Instant, tz: TimeZone, slotMinutes: Int): Slot {
        val today = now.toLocalDateTime(tz).date
        return slotsFor(today, tz, slotMinutes).last { it.startInstant <= now }
    }

    /** Builds a block for the slot starting at [startInstant]; the block belongs to the day it starts on. */
    fun blockAt(startInstant: Instant, tz: TimeZone, durationMinutes: Int, actionId: ActionId): TimeBlock {
        val local = startInstant.toLocalDateTime(tz)
        return TimeBlock(local.date, local.hour * 60 + local.minute, durationMinutes, startInstant, actionId)
    }

    /** "HH:mm" for a wall-clock minute of the day. */
    fun minuteLabel(minuteOfDay: Int): String {
        val h = minuteOfDay / 60
        val m = minuteOfDay % 60
        return h.toString().padStart(2, '0') + ":" + m.toString().padStart(2, '0')
    }

    /** [time] moved by [minutes], wrapping round midnight. */
    fun shiftTime(time: LocalTime, minutes: Int): LocalTime {
        val day = 24 * 60
        val total = ((time.hour * 60 + time.minute + minutes) % day + day) % day
        return LocalTime(total / 60, total % 60)
    }

    /** Index 0..6 of [date] within the week starting [weekStart], or null when outside it. */
    fun dayIndex(weekStart: LocalDate, date: LocalDate): Int? =
        weekStart.daysUntil(date).takeIf { it in 0 until DAYS_PER_WEEK }
}
