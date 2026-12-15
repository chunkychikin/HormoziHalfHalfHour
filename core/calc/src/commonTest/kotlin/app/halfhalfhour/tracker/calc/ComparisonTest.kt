package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.testing.Fixtures
import app.halfhalfhour.tracker.testing.Fixtures.Sydney
import app.halfhalfhour.tracker.testing.Fixtures.WeekStart
import app.halfhalfhour.tracker.testing.Fixtures.instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days

class ComparisonTest {
    private val store = Fixtures.seededStore(now = instant(LocalDate(2027, 1, 4), 0, 0))
    private val categories = store.allCategories()
    private val actions = store.allActions()
    private val lastWeekBlocks = Fixtures.weekBlocks(actions)
    private val doomscroll = Fixtures.actionNamed(actions, "Doomscroll")

    /** The fixture week moved forward 7 days, with every second Doomscroll block removed. */
    private val thisWeekBlocks = run {
        var keep = false
        lastWeekBlocks.mapNotNull { b ->
            if (b.actionId == doomscroll.id) { keep = !keep; if (!keep) return@mapNotNull null }
            b.copy(localDate = b.localDate.plus(7, DateTimeUnit.DAY), startInstant = b.startInstant + 7.days)
        }
    }

    @Test fun CALC_14_delta_vs_last_week() {
        val thisWeek = WeekStart.plus(7, DateTimeUnit.DAY)
        val now = instant(LocalDate(2026, 12, 28), 0, 0)
        val previous = WeekSummaryCalculator.summarize(WeekStart, lastWeekBlocks, categories, actions, now, Sydney)
        val current = WeekSummaryCalculator.summarize(thisWeek, thisWeekBlocks, categories, actions, now + 7.days, Sydney)
        val deltas = Comparison.deltas(current, previous).associateBy { it.categoryId }
        val leaks = Fixtures.categoryNamed(categories, "Low-Leverage / Leaks").id
        assertEquals(-6.0, deltas.getValue(leaks).hoursDelta)
        categories.filter { it.id != leaks }.forEach { assertEquals(0.0, deltas.getValue(it.id).hoursDelta, it.name) }
        // Shares of logged time: last week 14/30.5, this week 8/24.5.
        val expectedPp = (8.0 / 24.5 - 14.0 / 30.5) * 100
        assertTrue(abs(expectedPp - deltas.getValue(leaks).pctPointsOfLoggedDelta) < 1e-9)
        val health = Fixtures.categoryNamed(categories, "Health & Recovery").id
        assertTrue(abs((14.5 / 24.5 - 14.5 / 30.5) * 100 - deltas.getValue(health).pctPointsOfLoggedDelta) < 1e-9)
    }

    @Test fun CALC_15_trend_series_with_empty_middle_week() {
        val third = WeekStart.plus(14, DateTimeUnit.DAY)
        val thirdWeekBlocks = lastWeekBlocks.map {
            it.copy(localDate = it.localDate.plus(14, DateTimeUnit.DAY), startInstant = it.startInstant + 14.days)
        }
        val points = Comparison.trend(WeekStart, third, lastWeekBlocks + thirdWeekBlocks, categories, actions, Sydney)
        assertEquals(listOf(WeekStart, WeekStart.plus(7, DateTimeUnit.DAY), third), points.map { it.weekStart })
        points.forEach { assertEquals(categories.size, it.hoursByCategory.size) }
        assertTrue(points[1].hoursByCategory.values.all { it == 0.0 })
        assertEquals(30.5, points[0].hoursByCategory.values.sum())
        assertEquals(30.5, points[2].hoursByCategory.values.sum())
    }
}
