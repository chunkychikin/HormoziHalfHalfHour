package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.model.ActionId
import app.halfhalfhour.tracker.model.Settings
import app.halfhalfhour.tracker.testing.Fixtures.Sydney
import app.halfhalfhour.tracker.testing.Fixtures.instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReminderPlannerTest {
    private val day = LocalDate(2026, 12, 15)
    private val next = LocalDate(2026, 12, 16)
    private val settings = Settings()

    @Test fun REM_01_reminder_four_hours_after_last_entry() {
        val at = ReminderPlanner.nextReminder(instant(day, 10, 0), instant(day, 10, 5), Sydney, settings)
        assertEquals(instant(day, 14, 0), at)
    }

    @Test fun REM_02_not_due_within_gap() {
        val now = instant(day, 13, 45)
        val at = ReminderPlanner.nextReminder(instant(day, 10, 0), now, Sydney, settings)
        assertTrue(at > now)
        assertEquals(instant(day, 14, 0), at)
    }

    @Test fun REM_03_silent_in_sleep_window_until_window_end() {
        val at = ReminderPlanner.nextReminder(instant(day, 20, 0), instant(day, 20, 0), Sydney, settings)
        assertEquals(instant(next, 7, 0), at)
        assertTrue(ReminderPlanner.inSleepWindow(instant(next, 0, 30), Sydney, settings))
        assertFalse(ReminderPlanner.inSleepWindow(instant(next, 7, 0), Sydney, settings))
        assertTrue(ReminderPlanner.inSleepWindow(instant(day, 23, 0), Sydney, settings))
    }

    @Test fun REM_04_no_repeat_after_reminder_until_next_morning() {
        val at = ReminderPlanner.nextReminder(instant(day, 10, 0), instant(day, 16, 0), Sydney, settings)
        assertEquals(instant(next, 7, 0), at)
    }

    @Test fun REM_04_new_entry_restarts_gap() {
        val at = ReminderPlanner.nextReminder(instant(day, 16, 15), instant(day, 16, 20), Sydney, settings)
        assertEquals(instant(day, 20, 15), at)
    }

    @Test fun nothing_logged_counts_gap_from_now() {
        val at = ReminderPlanner.nextReminder(null, instant(day, 9, 0), Sydney, settings)
        assertEquals(instant(day, 13, 0), at)
    }

    @Test fun last_entry_end_uses_block_duration() {
        val blocks = listOf(
            TimeMath.blockAt(instant(day, 9, 0), Sydney, 15, ActionId(1)),
            TimeMath.blockAt(instant(day, 9, 45), Sydney, 15, ActionId(1)),
        )
        assertEquals(instant(day, 10, 0), ReminderPlanner.lastEntryEnd(blocks))
        assertNull(ReminderPlanner.lastEntryEnd(emptyList()))
    }

    @Test fun non_wrapping_window_and_custom_gap() {
        val s = Settings(reminderGapHours = 2, sleepWindowStart = LocalTime(1, 0), sleepWindowEnd = LocalTime(9, 0))
        assertEquals(instant(day, 12, 0), ReminderPlanner.nextReminder(instant(day, 10, 0), instant(day, 10, 0), Sydney, s))
        assertEquals(instant(next, 9, 0), ReminderPlanner.nextReminder(instant(day, 23, 30), instant(day, 23, 30), Sydney, s))
    }

    @Test fun window_end_on_dst_start_day_is_real_local_time() {
        val dstDay = LocalDate(2026, 10, 3) // clocks go forward early on 4 Oct
        val at = ReminderPlanner.nextReminder(instant(dstDay, 21, 0), instant(dstDay, 21, 0), Sydney, settings)
        assertEquals(instant(LocalDate(2026, 10, 4), 7, 0), at)
    }
}
