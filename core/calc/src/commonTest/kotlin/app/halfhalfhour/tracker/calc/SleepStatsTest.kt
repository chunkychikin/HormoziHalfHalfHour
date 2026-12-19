package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.testing.Fixtures
import app.halfhalfhour.tracker.testing.Fixtures.Sydney
import app.halfhalfhour.tracker.testing.Fixtures.instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes

class SleepStatsTest {
    private val store = Fixtures.seededStore()
    private val actions = store.allActions()
    private val sleep = actions.first { it.isSleep }
    private val work = Fixtures.actionNamed(actions, "Work")
    private val mon = LocalDate(2026, 12, 14)
    private val tue = LocalDate(2026, 12, 15)

    private fun run(date: LocalDate, h: Int, m: Int, slots: Int, actionId: app.halfhalfhour.tracker.model.ActionId = sleep.id) =
        (0 until slots).map { TimeMath.blockAt(instant(date, h, m) + (it * Fixtures.SLOT_MINUTES).minutes, Sydney, Fixtures.SLOT_MINUTES, actionId) }

    @Test fun SLEEP_01_night_hours_exclude_naps() {
        val night = SleepStats.nights(listOf(mon), Fixtures.weekBlocks(actions), actions, Sydney).single()
        assertEquals(5.25, night.hours)
        assertEquals(2, night.napCount)
        assertEquals(3, SleepStats.runs(Fixtures.weekBlocks(actions), actions, Sydney).count { it.wakeDate == mon })
    }

    @Test fun SLEEP_02_run_across_midnight_belongs_to_wake_date() {
        val blocks = run(mon, 23, 0, 32) // 23:00 Mon to 07:00 Tue
        val nights = SleepStats.nights(listOf(mon, tue), blocks, actions, Sydney)
        assertEquals(listOf(tue), nights.map { it.wakeDate })
        assertEquals(8.0, nights.single().hours)
    }

    @Test fun SLEEP_03_bed_and_wake_from_longest_run() {
        val night = SleepStats.nights(listOf(mon), Fixtures.weekBlocks(actions), actions, Sydney).single()
        assertEquals(LocalTime(2, 45), night.bedTime)
        assertEquals(LocalTime(8, 0), night.wakeTime)
    }

    @Test fun gap_or_other_action_splits_runs() {
        val blocks = run(mon, 1, 0, 4) + run(mon, 2, 0, 1, work.id) + run(mon, 2, 15, 8)
        val runs = SleepStats.runs(blocks, actions, Sydney)
        assertEquals(2, runs.size)
        assertEquals(2.0, SleepStats.nights(listOf(mon), blocks, actions, Sydney).single().hours)
    }

    @Test fun SLEEP_06_unrated_nights_skip_quality_average_but_count_hours() {
        val blocks = run(mon, 0, 0, 28) + run(tue, 0, 0, 32)
        val nights = SleepStats.nights(listOf(mon, tue), blocks, actions, Sydney, ratings = mapOf(mon to 4))
        val week = SleepStats.week(nights)
        assertEquals(4.0, week.averageQuality)
        assertEquals(7.5, week.averageHours)
        assertNull(SleepStats.week(SleepStats.nights(listOf(mon), blocks, actions, Sydney)).averageQuality)
        assertNull(SleepStats.week(emptyList()).averageHours)
    }

    @Test fun SLEEP_04_consistency_uses_anchor_offsets_across_midnight() {
        val s = SleepStats.spread(listOf(LocalTime(23, 0), LocalTime(23, 30), LocalTime(0, 30)))!!
        assertEquals(LocalTime(23, 40), s.average)
        assertEquals(37.4166, s.stdDevMinutes, 1e-3)
        assertEquals("37 min", Format.minutes(s.stdDevMinutes))
        // Same answer whichever night is the anchor.
        val other = SleepStats.spread(listOf(LocalTime(0, 30), LocalTime(23, 0), LocalTime(23, 30)))!!
        assertEquals(s.average, other.average)
        assertEquals(s.stdDevMinutes, other.stdDevMinutes, 1e-9)
    }

    @Test fun SLEEP_04_average_can_land_after_midnight() {
        val s = SleepStats.spread(listOf(LocalTime(23, 0), LocalTime(23, 30), LocalTime(1, 30)))!!
        assertEquals(LocalTime(0, 0), s.average)
        val wake = SleepStats.spread(listOf(LocalTime(7, 0), LocalTime(8, 0)))!!
        assertEquals(LocalTime(7, 30), wake.average)
        assertEquals(30.0, wake.stdDevMinutes, 1e-9)
    }

    @Test fun SLEEP_05_one_night_shows_dash() {
        assertNull(SleepStats.spread(listOf(LocalTime(23, 0))))
        assertEquals("-", Format.minutes(SleepStats.spread(listOf(LocalTime(23, 0)))?.stdDevMinutes))
    }
}
