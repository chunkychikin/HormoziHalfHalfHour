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

class DashboardTest {
    private val store = Fixtures.seededStore()
    private val categories = store.allCategories()
    private val actions = store.allActions()
    private val blocks = Fixtures.weekBlocks(actions)
    private val weekEnd = instant(LocalDate(2026, 12, 21), 0, 0)
    private val summary = WeekSummaryCalculator.summarize(WeekStart, blocks, categories, actions, weekEnd, Sydney)
    private fun close(e: Double, a: Double) = assertTrue(abs(e - a) < 1e-9, "expected $e but was $a")

    @Test fun DASH_01_weeks_newest_first_from_first_logged_week() {
        val shifted = blocks.map { it.copy(startInstant = it.startInstant + 14.days, localDate = it.localDate.plus(14, DateTimeUnit.DAY)) }
        val today = LocalDate(2027, 1, 6) // Wednesday of the week starting 4 Jan
        val weeks = DashboardModels.weeks(blocks + shifted, today)
        assertEquals(listOf(LocalDate(2027, 1, 4), LocalDate(2026, 12, 28), LocalDate(2026, 12, 21), WeekStart), weeks)
        assertEquals(listOf(LocalDate(2027, 1, 4)), DashboardModels.weeks(emptyList(), today))
    }

    @Test fun DASH_02_headline_figures_format_like_the_sheet() {
        assertEquals("30.5 h", Format.hours(summary.totalHours))
        assertEquals("18.2%", Format.percent(summary.pctOfWeekLogged))
        assertEquals("137.5 h", Format.hours(summary.unloggedHours))
        assertEquals("Health & Recovery", summary.topCategory?.name)
        assertEquals("Doomscroll", summary.topAction?.name)
    }

    @Test fun DASH_03_donut_has_4_slices_and_zero_category_only_in_legend() {
        val slices = DashboardModels.donut(summary)
        assertEquals(4, slices.size)
        assertTrue(slices.none { it.category.name == "Education/Upskilling" })
        assertTrue(summary.categoryRows.any { it.category.name == "Education/Upskilling" && it.totalHours == 0.0 })
        close(1.0, slices.sumOf { it.fraction })
        close(0.0, slices.first().startFraction)
        close(slices[0].fraction, slices[1].startFraction)
        assertEquals(listOf("1.75 h", "14.5 h", "14 h", "0.25 h"), slices.map { Format.hours(it.hours) })
        val empty = WeekSummaryCalculator.summarize(WeekStart, emptyList(), categories, actions, weekEnd, Sydney)
        assertTrue(DashboardModels.donut(empty).isEmpty())
    }

    @Test fun DASH_04_seven_bars_monday_tallest() {
        val bars = DashboardModels.dayBars(summary)
        assertEquals(7, bars.size)
        close(21.75, bars[0].totalHours)
        close(8.75, bars[1].totalHours)
        close(1.0, bars[0].heightFraction)
        close(8.75 / 21.75, bars[1].heightFraction)
        assertTrue(bars.drop(2).all { it.totalHours == 0.0 && it.segments.isEmpty() })
        close(bars[0].totalHours, bars[0].segments.sumOf { it.hours })
        assertEquals(4, bars[0].segments.size)
        close(1.0, bars[0].segments.sumOf { it.heightFraction })
        close(8.75 / 21.75, bars[1].segments.sumOf { it.heightFraction })
    }

    @Test fun DASH_05_deltas_formatted_with_sign() {
        val doom = Fixtures.actionNamed(actions, "Doomscroll")
        var dropped = 0
        val thisWeek = blocks.filter { !(it.actionId == doom.id && dropped++ % 2 == 0) }
            .map { it.copy(startInstant = it.startInstant + 7.days, localDate = it.localDate.plus(7, DateTimeUnit.DAY)) }
        val next = WeekStart.plus(7, DateTimeUnit.DAY)
        val current = WeekSummaryCalculator.summarize(next, thisWeek, categories, actions, instant(next.plus(7, DateTimeUnit.DAY), 0, 0), Sydney)
        val deltas = DashboardModels.deltasByCategory(current, summary)
        val leaks = categories.first { it.isLeak }
        assertEquals("−6 h", Format.signedHours(deltas.getValue(leaks.id).hoursDelta))
        assertEquals("−13.2 pp", Format.signedPoints(deltas.getValue(leaks.id).pctPointsOfLoggedDelta))
        val health = Fixtures.categoryNamed(categories, "Health & Recovery")
        assertEquals("0", Format.signedHours(deltas.getValue(health.id).hoursDelta).removeSuffix(" h"))
        assertEquals("+11.6 pp", Format.signedPoints(deltas.getValue(health.id).pctPointsOfLoggedDelta))
    }

    @Test fun DASH_06_trend_has_a_line_per_category_over_all_weeks() {
        val last = WeekStart.plus(14, DateTimeUnit.DAY)
        val points = Comparison.trend(WeekStart, last, blocks, categories, actions, Sydney)
        val chart = DashboardModels.trend(points.reversed(), categories)
        assertEquals(listOf(WeekStart, WeekStart.plus(7, DateTimeUnit.DAY), last), chart.weeks)
        assertEquals(categories.size, chart.series.size)
        close(14.5, chart.maxHours)
        val health = chart.series.first { it.category.name == "Health & Recovery" }
        assertEquals(listOf(14.5, 0.0, 0.0), health.hours)
        assertEquals(listOf(1.0, 0.0, 0.0), health.fractions)
    }

    @Test fun DASH_07_chart_colours_stand_out_in_both_themes() {
        categories.forEach { c ->
            val p = CategoryColors.chart(c.colorHex)
            assertTrue(CategoryColors.contrastRatio(p.light, CategoryColors.LIGHT_BACKGROUND) >= CategoryColors.MIN_GRAPHIC_CONTRAST, "${c.name} light ${p.light}")
            assertTrue(CategoryColors.contrastRatio(p.dark, CategoryColors.DARK_BACKGROUND) >= CategoryColors.MIN_GRAPHIC_CONTRAST, "${c.name} dark ${p.dark}")
        }
        val colours = categories.map { CategoryColors.chart(it.colorHex).light }
        assertEquals(colours.size, colours.toSet().size)
    }

    @Test fun format_rounding_and_empty() {
        assertEquals("0 h", Format.hours(0.0))
        assertEquals("21.75 h", Format.hours(21.75))
        assertEquals("0%", Format.percent(0.0))
        assertEquals("+1.5 h", Format.signedHours(1.5))
        assertEquals("0 pp", Format.signedPoints(0.04))
        assertEquals("37 min", Format.minutes(37.4166))
        assertEquals("-", Format.minutes(null))
    }
}
