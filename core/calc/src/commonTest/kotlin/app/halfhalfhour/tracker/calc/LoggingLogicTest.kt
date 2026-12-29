package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.TimeBlock
import app.halfhalfhour.tracker.testing.Fixtures
import app.halfhalfhour.tracker.testing.Fixtures.Sydney
import app.halfhalfhour.tracker.testing.Fixtures.actionNamed
import app.halfhalfhour.tracker.testing.Fixtures.instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LoggingLogicTest {
    private val day = LocalDate(2026, 12, 15)
    private val slot = Fixtures.SLOT_MINUTES
    private val store = Fixtures.seededStore()
    private val actions = store.allActions()
    private val categories = store.allCategories()

    private fun block(hour: Int, minute: Int, action: Action, date: LocalDate = day): TimeBlock =
        TimeMath.blockAt(instant(date, hour, minute), Sydney, slot, action.id)

    private fun rows(blocks: List<TimeBlock>, now: kotlin.time.Instant = instant(day, 23, 59)) =
        DayTimeline.build(day, Sydney, slot, blocks, actions, categories, now)

    @Test fun LOG_01_opens_on_current_slot() {
        val r = rows(emptyList(), now = instant(day, 9, 17))
        val target = DayTimeline.scrollTarget(r)
        assertEquals(9 * 60 + 15, r[target].slot.startMinute)
        assertEquals(1, r.count { it.isCurrent })
        assertTrue(r[target + 1].isFuture)
        assertTrue(!r[target].isFuture)
    }

    @Test fun LOG_01_other_day_scrolls_to_top() {
        val r = rows(emptyList(), now = instant(LocalDate(2026, 12, 16), 9, 17))
        assertEquals(0, DayTimeline.scrollTarget(r))
    }

    @Test fun LOG_02_logged_block_shows_action_and_category() {
        val work = actionNamed(actions, "Work")
        val r = rows(listOf(block(9, 0, work)))
        val row = r.first { it.slot.startMinute == 9 * 60 }
        assertEquals(work.id, row.action?.id)
        assertEquals(work.categoryId, row.category?.id)
        assertTrue(row.isRunStart)
    }

    @Test fun LOG_04_range_selects_8_rows_in_either_direction() {
        val r = rows(emptyList())
        val a = r.indexOfFirst { it.slot.startMinute == 7 * 60 }
        val b = r.indexOfFirst { it.slot.startMinute == 8 * 60 + 45 }
        assertEquals(8, DayTimeline.range(r, a, b).size)
        assertEquals(DayTimeline.range(r, a, b), DayTimeline.range(r, b, a))
    }

    @Test fun LOG_04_range_skips_future_slots() {
        val r = rows(emptyList(), now = instant(day, 8, 10))
        val a = r.indexOfFirst { it.slot.startMinute == 7 * 60 }
        val b = r.indexOfFirst { it.slot.startMinute == 8 * 60 + 45 }
        // 07:00, 07:15, 07:30, 07:45, 08:00 (current) are allowed.
        assertEquals(5, DayTimeline.range(r, a, b).size)
    }

    @Test fun LOG_05_same_as_previous_uses_nearest_logged_row() {
        val walk = actionNamed(actions, "Walk dog")
        val work = actionNamed(actions, "Work")
        val r = rows(listOf(block(7, 0, work), block(8, 45, walk)))
        val nine = r.indexOfFirst { it.slot.startMinute == 9 * 60 }
        assertEquals(walk.id, DayTimeline.previousAction(r, nine)?.id)
    }

    @Test fun LOG_05_same_as_previous_falls_back_then_null() {
        val sleep = actionNamed(actions, "Sleep")
        val r = rows(emptyList())
        assertEquals(sleep.id, DayTimeline.previousAction(r, 4, fallback = sleep)?.id)
        assertNull(DayTimeline.previousAction(r, 4))
    }

    @Test fun run_start_marks_only_first_row_of_a_run() {
        val work = actionNamed(actions, "Work")
        val r = rows(listOf(block(9, 0, work), block(9, 15, work), block(9, 30, work)))
        val starts = r.filter { it.isRunStart }.map { it.slot.startMinute }
        assertEquals(listOf(9 * 60), starts)
    }

    @Test fun LOG_06_picker_order_favourites_recent_categories() {
        val work = actionNamed(actions, "Work")
        val doom = actionNamed(actions, "Doomscroll")
        val withFav = actions.map { if (it.id == work.id) it.copy(isFavourite = true) else it }
        val blocks = listOf(block(8, 0, doom), block(9, 0, work))
        val c = ActionPicker.content(withFav, categories, blocks)
        assertEquals(listOf(work.id), c.favourites.map { it.id })
        assertEquals(listOf(doom.id), c.recent.map { it.id })
        assertEquals(categories.sortedBy { it.priority }.map { it.id }, c.groups.map { it.category.id })
        assertTrue(c.results.isEmpty())
    }

    @Test fun LOG_06_recent_leaves_out_the_repeat_action() {
        val all = Fixtures.weekBlocks(actions)
        val last = ActionPicker.content(actions, categories, all).recent.first()
        assertTrue(ActionPicker.content(actions, categories, all, repeat = last.id).recent.none { it.id == last.id })
    }

    @Test fun LOG_11_sheet_shows_start_and_end_time() {
        val slots = TimeMath.slotsFor(LocalDate(2026, 12, 15), Sydney, 15)
        assertEquals("06:15 to 06:30", TimeMath.rangeLabel(slots[25], slots[25], Sydney))
        assertEquals("07:00 to 09:00", TimeMath.rangeLabel(slots[28], slots[35], Sydney))
        assertEquals("23:45 to 00:00", TimeMath.rangeLabel(slots.last(), slots.last(), Sydney))
    }

    @Test fun LOG_06_recent_is_capped_newest_first_and_distinct() {
        val names = listOf("Deep Work", "Work", "Reading", "Planning", "Gaming", "Social", "Leetcode")
        val blocks = names.mapIndexed { i, n -> block(i, 0, actionNamed(actions, n)) } + block(10, 0, actionNamed(actions, "Leetcode"))
        val recent = ActionPicker.content(actions, categories, blocks).recent.map { it.name }
        assertEquals(listOf("Leetcode", "Social", "Gaming", "Planning", "Reading"), recent)
        assertEquals(ActionPicker.DEFAULT_RECENT_LIMIT, recent.size)
    }

    @Test fun LOG_07_search_is_case_insensitive_and_hides_archived() {
        val dog = actionNamed(actions, "Walk dog")
        val withArchived = actions.map { if (it.id == dog.id) it.copy(archived = true) else it }
        assertEquals(
            setOf("Doomscroll", "Walk dog"),
            ActionPicker.content(actions, categories, emptyList(), query = "DO").results.map { it.name }.toSet(),
        )
        assertEquals(
            listOf("Doomscroll"),
            ActionPicker.content(withArchived, categories, emptyList(), query = "do").results.map { it.name },
        )
    }

    @Test fun archived_category_hides_its_actions_everywhere() {
        val leaks = categories.first { it.isLeak }
        val archived = categories.map { if (it.id == leaks.id) it.copy(archived = true) else it }
        val doom = actionNamed(actions, "Doomscroll")
        val c = ActionPicker.content(actions, archived, listOf(block(9, 0, doom)))
        assertTrue(c.groups.none { it.category.id == leaks.id })
        assertTrue(c.recent.none { it.id == doom.id })
        assertTrue(ActionPicker.content(actions, archived, emptyList(), "doom").results.isEmpty())
    }

    @Test fun LOG_09_week_grid_has_a_row_per_wall_clock_slot() {
        val gym = actionNamed(actions, "Gym / Climbing")
        val blocks = listOf(block(9, 0, gym, Fixtures.WeekStart))
        val grid = WeekGridBuilder.build(Fixtures.WeekStart, Sydney, slot, blocks, actions, categories, instant(day, 12, 0))
        assertEquals(7, grid.days.size)
        assertEquals(24 * 60 / slot, grid.rows.size)
        val nine = grid.rows.first { it.startMinute == 9 * 60 }
        assertEquals(gym.id, nine.cells[0]?.action?.id)
        assertNull(nine.cells[1]?.action)
    }

    @Test fun week_grid_dst_start_day_has_null_cells_for_skipped_hour() {
        val weekStart = LocalDate(2026, 9, 28) // contains Sun 4 Oct 2026
        val grid = WeekGridBuilder.build(weekStart, Sydney, slot, emptyList(), actions, categories, instant(day, 12, 0))
        val sunday = 6
        val skipped = grid.rows.filter { it.startMinute in (2 * 60) until (3 * 60) }
        assertEquals(60 / slot, skipped.size)
        assertTrue(skipped.all { it.cells[sunday] == null })
        assertTrue(grid.rows.all { it.cells[0] != null })
    }

    @Test fun short_label_trims_to_four_characters() {
        assertEquals("Gym", WeekGridBuilder.shortLabel("Gym"))
        assertEquals("Buil", WeekGridBuilder.shortLabel("Build / Code"))
        assertEquals("Walk", WeekGridBuilder.shortLabel("Walk dog"))
    }

    @Test fun labels_and_scroll_lead() {
        assertEquals("09:15", TimeMath.minuteLabel(9 * 60 + 15))
        assertEquals("00:00", TimeMath.minuteLabel(0))
        val r = rows(emptyList(), now = instant(day, 9, 17))
        assertEquals("09:15", r[DayTimeline.scrollTarget(r)].slot.label)
        assertEquals("08:30", r[DayTimeline.scrollTarget(r, leadRows = 3)].slot.label)
        assertEquals(0, DayTimeline.scrollTarget(r, leadRows = 1000))
        assertTrue(r.first { it.slot.label == "09:00" }.slot.isHourStart)
    }

    @Test fun shift_time_wraps_midnight() {
        assertEquals(kotlinx.datetime.LocalTime(0, 15), TimeMath.shiftTime(kotlinx.datetime.LocalTime(23, 45), 30))
        assertEquals(kotlinx.datetime.LocalTime(23, 45), TimeMath.shiftTime(kotlinx.datetime.LocalTime(0, 15), -30))
    }

    @Test fun same_as_previous_at_top_of_day_uses_yesterday() {
        val walk = actionNamed(actions, "Walk dog")
        val yesterday = LocalDate(2026, 12, 14)
        val blocks = listOf(block(23, 45, walk, yesterday))
        val r = rows(blocks)
        val fallback = DayTimeline.lastActionBefore(blocks, r.first().slot.startInstant, actions)
        assertEquals(walk.id, DayTimeline.previousAction(r, 0, fallback)?.id)
    }

    @Test fun week_grid_column_skips_missing_cells() {
        val weekStart = LocalDate(2026, 9, 28)
        val grid = WeekGridBuilder.build(weekStart, Sydney, slot, emptyList(), actions, categories, instant(day, 12, 0))
        assertEquals(TimeMath.slotsFor(LocalDate(2026, 10, 4), Sydney, slot).size, grid.column(6).size)
        assertEquals(24 * 60 / slot, grid.column(0).size)
    }
}
