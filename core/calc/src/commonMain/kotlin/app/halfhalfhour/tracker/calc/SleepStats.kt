package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.TimeBlock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Contiguous sleep blocks. It belongs to the local date it ends on. */
data class SleepRun(val start: Instant, val end: Instant, val wakeDate: LocalDate) {
    val minutes: Long get() = (end - start).inWholeMinutes
}

/**
 * One night: the longest sleep run ending on [wakeDate]. Shorter runs that day are naps and
 * are not counted (specs/sleep.md).
 */
data class SleepNight(
    val wakeDate: LocalDate,
    val hours: Double,
    val bedTime: LocalTime,
    val wakeTime: LocalTime,
    val napCount: Int,
    val quality: Int?,
)

data class SleepWeek(
    val nights: List<SleepNight>,
    /** Average night hours over the nights that have sleep logged, or null when none do. */
    val averageHours: Double?,
    /** Average rating over rated nights only, or null when none are rated (SLEEP-06). */
    val averageQuality: Double?,
    val bedTimes: TimeSpread?,
    val wakeTimes: TimeSpread?,
)

/** Average clock time and population standard deviation in minutes (SLEEP-04). */
data class TimeSpread(val average: LocalTime, val stdDevMinutes: Double)

object SleepStats {
    private const val MINUTES_PER_HOUR = 60.0

    /** Merges sleep blocks that touch end to start into runs. Any is_sleep action continues a run. */
    fun runs(blocks: List<TimeBlock>, actions: List<Action>, tz: TimeZone): List<SleepRun> {
        val sleepIds = actions.filter { it.isSleep }.map { it.id }.toSet()
        val sleep = blocks.filter { it.actionId in sleepIds }.sortedBy { it.startInstant }
        val runs = mutableListOf<Pair<Instant, Instant>>()
        for (b in sleep) {
            val end = b.startInstant + b.durationMinutes.minutes
            val last = runs.lastOrNull()
            if (last != null && last.second == b.startInstant) runs[runs.lastIndex] = last.first to end else runs += b.startInstant to end
        }
        return runs.map { (start, end) -> SleepRun(start, end, end.toLocalDateTime(tz).date) }
    }

    /** The night for each date in [wakeDates] that has sleep logged. */
    fun nights(
        wakeDates: List<LocalDate>,
        blocks: List<TimeBlock>,
        actions: List<Action>,
        tz: TimeZone,
        ratings: Map<LocalDate, Int> = emptyMap(),
    ): List<SleepNight> {
        val byDate = runs(blocks, actions, tz).groupBy { it.wakeDate }
        return wakeDates.mapNotNull { date ->
            val runs = byDate[date] ?: return@mapNotNull null
            val main = runs.maxWith(compareBy<SleepRun> { it.minutes }.thenByDescending { it.start })
            SleepNight(
                wakeDate = date,
                hours = main.minutes / MINUTES_PER_HOUR,
                bedTime = main.start.toLocalDateTime(tz).time,
                wakeTime = main.end.toLocalDateTime(tz).time,
                napCount = runs.size - 1,
                quality = ratings[date],
            )
        }
    }

    fun week(nights: List<SleepNight>): SleepWeek {
        val rated = nights.mapNotNull { it.quality }
        return SleepWeek(
            nights = nights,
            averageHours = nights.takeIf { it.isNotEmpty() }?.map { it.hours }?.average(),
            averageQuality = rated.takeIf { it.isNotEmpty() }?.average(),
            bedTimes = spread(nights.map { it.bedTime }),
            wakeTimes = spread(nights.map { it.wakeTime }),
        )
    }

    /**
     * Anchor method (owner, 19 Dec 2026): the first time is the anchor; every time becomes an
     * offset from it, wrapped into -12 h..+12 h so 00:30 after a 23:00 anchor is +90 min, not
     * -22.5 h. Average = anchor + mean offset; spread = population standard deviation of the
     * offsets. Null with fewer than [MIN_NIGHTS_FOR_SPREAD] times (SLEEP-05).
     */
    fun spread(times: List<LocalTime>): TimeSpread? {
        if (times.size < MIN_NIGHTS_FOR_SPREAD) return null
        val anchor = minuteOfDay(times.first())
        val offsets = times.map { wrap(minuteOfDay(it) - anchor) }
        val mean = offsets.average()
        val variance = offsets.sumOf { (it - mean) * (it - mean) } / offsets.size
        val averageMinute = ((anchor + mean.roundToInt()) % MINUTES_PER_DAY + MINUTES_PER_DAY) % MINUTES_PER_DAY
        return TimeSpread(LocalTime(averageMinute / 60, averageMinute % 60), sqrt(variance))
    }

    const val MIN_NIGHTS_FOR_SPREAD: Int = 2
    private const val MINUTES_PER_DAY = 24 * 60
    private const val HALF_DAY = MINUTES_PER_DAY / 2

    private fun minuteOfDay(t: LocalTime) = t.hour * 60 + t.minute

    /** Folds a difference in minutes into -720..719. */
    private fun wrap(diff: Int): Int = ((diff + HALF_DAY) % MINUTES_PER_DAY + MINUTES_PER_DAY) % MINUTES_PER_DAY - HALF_DAY
}
