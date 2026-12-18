package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.model.Settings
import app.halfhalfhour.tracker.model.TimeBlock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * When to send the "what did you just do?" reminder. One reminder is scheduled at a time and
 * recomputed on every save and app start, so it never repeats on its own.
 */
object ReminderPlanner {

    /** End of the latest logged block, or null when nothing is logged. */
    fun lastEntryEnd(blocks: List<TimeBlock>): Instant? =
        blocks.maxOfOrNull { it.startInstant + it.durationMinutes.minutes }

    /**
     * Last entry end + the reminder gap. If that time has already passed, the next sleep-window
     * end (07:00 by default) after [now]. Any time inside the sleep window moves to its end.
     */
    fun nextReminder(lastEntryEnd: Instant?, now: Instant, tz: TimeZone, settings: Settings): Instant {
        val gap = settings.reminderGapHours.hours
        var at = (lastEntryEnd ?: now) + gap
        if (at < now) at = nextWindowEnd(now, tz, settings)
        if (inSleepWindow(at, tz, settings)) at = nextWindowEnd(at, tz, settings)
        return at
    }

    fun inSleepWindow(at: Instant, tz: TimeZone, settings: Settings): Boolean {
        val t = at.toLocalDateTime(tz).time
        val start = settings.sleepWindowStart
        val end = settings.sleepWindowEnd
        return if (start <= end) t >= start && t < end else t >= start || t < end
    }

    /** The first sleep-window end strictly after [after]. */
    fun nextWindowEnd(after: Instant, tz: TimeZone, settings: Settings): Instant {
        val local = after.toLocalDateTime(tz)
        val today = at(local.date, settings.sleepWindowEnd, tz)
        return if (today > after) today else at(local.date.plus(1, DateTimeUnit.DAY), settings.sleepWindowEnd, tz)
    }

    private fun at(date: kotlinx.datetime.LocalDate, time: LocalTime, tz: TimeZone): Instant =
        LocalDateTime(date, time).toInstant(tz)
}
