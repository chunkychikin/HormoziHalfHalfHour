package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.model.Settings
import app.halfhalfhour.tracker.testing.Fixtures
import app.halfhalfhour.tracker.testing.ok
import app.halfhalfhour.tracker.testing.Fixtures.Sydney
import app.halfhalfhour.tracker.testing.Fixtures.WeekStart
import app.halfhalfhour.tracker.testing.Fixtures.instant
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class WeekSummaryTest {
    private val store = Fixtures.seededStore()
    private val categories = store.allCategories()
    private val actions = store.allActions()
    private val blocks = Fixtures.weekBlocks(actions)
    private val expected = Fixtures.expected
    private val weekEnd = instant(LocalDate(2026, 12, 21), 0, 0)

    private fun summary(now: Instant = weekEnd, b: List<app.halfhalfhour.tracker.model.TimeBlock> = blocks) =
        WeekSummaryCalculator.summarize(WeekStart, b, categories, actions, now, Sydney)

    private fun num(key: String) = expected[key]!!.jsonPrimitive.double
    private fun close(e: Double, a: Double, msg: String = "") = assertTrue(abs(e - a) < 1e-9, "$msg expected $e but was $a")

    @Test fun CALC_01_total_hours_from_filled_blocks() {
        val s = summary()
        assertEquals(expected["filledBlocks"]!!.jsonPrimitive.int, s.filledBlocks)
        close(num("totalHours"), s.totalHours)
    }

    @Test fun CALC_02_percent_of_week_logged() = close(num("percentOfWeekLogged"), summary().pctOfWeekLogged)

    @Test fun CALC_03_whole_week_unlogged_after_week_ends() {
        val s = summary()
        close(num("unloggedHoursWholeWeek"), s.unloggedHoursWholeWeek)
        close(num("unloggedHoursWholeWeek"), s.unloggedHours)
    }

    @Test fun CALC_04_unlogged_counts_only_elapsed_time() {
        val s = summary(now = instant(LocalDate(2026, 12, 15), 9, 15))
        close(33.25, s.hoursElapsed)
        close(num("unloggedHoursAt_2026-12-15T09:15"), s.unloggedHours)
    }

    @Test fun CALC_05_category_by_day_table() {
        val s = summary()
        val byDay = expected["categoryByDay"]!!.jsonObject
        for (row in s.categoryRows) {
            val exp = byDay[row.category.name]!!.jsonArray.map { it.jsonPrimitive.double }
            assertEquals(exp, row.hoursByDay, row.category.name)
        }
        assertEquals(expected["dayTotals"]!!.jsonArray.map { it.jsonPrimitive.double }, s.dayTotals)
    }

    @Test fun CALC_06_category_percent_of_logged_and_week() {
        val totals = expected["categoryTotals"]!!.jsonObject
        for (row in summary().categoryRows) {
            val e = totals[row.category.name]!!.jsonObject
            close(e["hours"]!!.jsonPrimitive.double, row.totalHours, row.category.name)
            assertTrue(abs(e["pctLogged"]!!.jsonPrimitive.double - row.pctOfLogged) < 1e-9, row.category.name)
            assertTrue(abs(e["pctWeek"]!!.jsonPrimitive.double - row.pctOfWeek) < 1e-9, row.category.name)
        }
    }

    @Test fun CALC_07_top_category() =
        assertEquals(expected["topCategory"]!!.jsonPrimitive.content, summary().topCategory?.name)

    @Test fun CALC_08_top_10_actions_with_tie_breaks() {
        val exp = expected["top10Actions"]!!.jsonArray.map {
            val o = it.jsonObject
            Triple(o["action"]!!.jsonPrimitive.content, o["category"]!!.jsonPrimitive.content, o["hours"]!!.jsonPrimitive.double)
        }
        val actual = summary().topActions.map { Triple(it.action.name, it.category.name, it.hours) }
        assertEquals(exp, actual)
        assertTrue(actual.none { it.first == "Errands / Commute" })
    }

    @Test fun CALC_09_top_action() =
        assertEquals(expected["topAction"]!!.jsonPrimitive.content, summary().topAction?.name)

    @Test fun CALC_10_empty_week() {
        val s = summary(b = emptyList())
        assertEquals(0, s.filledBlocks)
        assertEquals(0.0, s.totalHours)
        assertEquals(0.0, s.pctOfWeekLogged)
        assertTrue(s.categoryRows.all { it.pctOfLogged == 0.0 && it.pctOfWeek == 0.0 })
        assertNull(s.topCategory)
        assertNull(s.topAction)
    }

    @Test fun CALC_11_categories_with_zero_hours_still_listed() {
        val edu = summary().categoryRows.single { it.category.name == "Education/Upskilling" }
        assertEquals(0.0, edu.totalHours)
    }

    @Test fun CALC_12_totals_survive_slot_length_change() {
        val before = summary()
        store.updateSettings(Settings(slotMinutes = 30))
        val after = summary()
        close(30.5, after.totalHours)
        assertEquals(before.categoryRows.map { it.totalHours }, after.categoryRows.map { it.totalHours })
    }

    @Test fun CALC_13_archived_items_still_counted() {
        val before = summary()
        val ps5 = Fixtures.actionNamed(actions, "Ps5")
        val leaks = Fixtures.categoryNamed(categories, "Low-Leverage / Leaks")
        store.archiveAction(ps5.id).ok()
        store.archiveCategory(leaks.id).ok()
        val after = WeekSummaryCalculator.summarize(WeekStart, blocks, store.allCategories(), store.allActions(), weekEnd, Sydney)
        close(before.totalHours, after.totalHours)
        val leakRow = after.categoryRows.single { it.category.id == leaks.id }
        assertTrue(leakRow.category.archived)
        close(14.0, leakRow.totalHours)
        assertTrue(after.topActions.single { it.action.id == ps5.id }.action.archived)
    }
}
