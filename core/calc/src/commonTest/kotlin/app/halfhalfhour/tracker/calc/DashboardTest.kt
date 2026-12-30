package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.model.TimeBlock
import app.halfhalfhour.tracker.testing.Fixtures
import app.halfhalfhour.tracker.testing.Fixtures.Sydney
import app.halfhalfhour.tracker.testing.Fixtures.WeekStart
import app.halfhalfhour.tracker.testing.Fixtures.instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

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
        assertEquals("30 h 30 min", Format.hours(summary.totalHours))
        assertEquals("18.2%", Format.percent(summary.pctOfWeekLogged))
        assertEquals("137 h 30 min", Format.hours(summary.unloggedHours))
        assertEquals("Health & Recovery", summary.topCategory?.name)
        assertEquals("Doomscroll", summary.topAction?.name)
    }

    @Test fun DASH_02_percentages_shown_together_share_a_basis() {
        val tuesday = WeekSummaryCalculator.summarize(WeekStart, blocks, categories, actions, instant(LocalDate(2026, 12, 15), 12, 0), Sydney)
        close(30.5 / 36.0, tuesday.pctOfElapsedLogged)
        close(1.0, tuesday.pctOfElapsedLogged + tuesday.unloggedHours / tuesday.hoursElapsed)
        assertTrue(!tuesday.isWeekOver)
        assertTrue(summary.isWeekOver)
        close(summary.pctOfWeekLogged, summary.pctOfElapsedLogged)
    }

    @Test fun DASH_03_split_is_biggest_first_with_empty_categories_apart() {
        val split = DashboardModels.categorySplit(summary)
        assertEquals(listOf("14 h 30 min", "14 h", "1 h 45 min", "15 min"), split.slices.map { Format.hours(it.hours) })
        assertEquals("Health & Recovery", split.slices.first().category.name)
        close(0.0, split.slices.first().startFraction)
        close(14.5 / 30.5, split.slices[1].startFraction)
        close(1.0, split.slices.sumOf { it.share })
        assertEquals(listOf("Education/Upskilling"), split.empty.map { it.name })
        val empty = WeekSummaryCalculator.summarize(WeekStart, emptyList(), categories, actions, weekEnd, Sydney)
        assertTrue(DashboardModels.categorySplit(empty).slices.isEmpty())
    }

    @Test fun DASH_08_leaks_are_totalled() {
        close(14.0, summary.leakHours)
        close(14.0 / 30.5, summary.leakPctOfLogged)
        assertEquals("Doomscroll", summary.topLeak?.action?.name)
        assertTrue(summary.topFocus!!.let { !it.category.isLeak && !it.action.isSleep })
        close(0.0, summarize(emptyList()).leakPctOfLogged)
    }

    private fun summarize(b: List<TimeBlock>) = WeekSummaryCalculator.summarize(WeekStart, b, categories, actions, weekEnd, Sydney)

    /** [leaks] and [work] blocks of 15 minutes in the fixture week. */
    private fun week(leaks: Int, work: Int): WeekSummary {
        val start = instant(WeekStart, 0, 0)
        val leak = Fixtures.actionNamed(actions, "Doomscroll")
        val focus = Fixtures.actionNamed(actions, "Work")
        return summarize((0 until leaks + work).map { TimeMath.blockAt(start + (15 * it).minutes, Sydney, 15, if (it < leaks) leak.id else focus.id) })
    }

    @Test fun DASH_09_one_takeaway_picks_what_matters_most() {
        val none = summarize(emptyList())
        assertEquals(Insight.NothingLogged, Insights.pick(none, summary))
        val up = assertIs<Insight.LeaksUp>(Insights.pick(week(10, 10), week(5, 15)))
        close(0.5, up.share); close(0.25, up.previousShare)
        assertEquals("Doomscroll", up.top?.action?.name)
        close(0.25, assertIs<Insight.LeaksDown>(Insights.pick(week(5, 15), week(10, 10))).share)
        assertIs<Insight.LeaksHigh>(Insights.pick(week(5, 15), week(5, 15)))
        assertEquals("Work", assertIs<Insight.HighOutput>(Insights.pick(week(0, 20), none)).focus.action.name)
    }

    @Test fun DASH_09_too_little_logged_is_not_compared() {
        assertIs<Insight.HighOutput>(Insights.pick(week(0, 20), week(3, 3)))
        assertIs<Insight.LeaksHigh>(Insights.pick(week(3, 3), week(0, 20)))
    }

    @Test fun DASH_10_a_week_in_progress_is_compared_with_the_same_point() {
        val next = WeekStart.plus(7, DateTimeUnit.DAY)
        // Monday 12:00: only last Monday's blocks before noon count.
        val noon = Comparison.samePointLastWeek(next, blocks, categories, actions, instant(next, 12, 0), Sydney)
        close(blocks.count { it.localDate == WeekStart && it.startMinute < 12 * 60 } * 0.25, noon.totalHours)
        val finished = Comparison.samePointLastWeek(next, blocks, categories, actions, instant(next.plus(9, DateTimeUnit.DAY), 0, 0), Sydney)
        close(30.5, finished.totalHours)
    }

    @Test fun LOG_14_month_shows_each_day_as_a_pie() {
        val now = instant(LocalDate(2026, 12, 16), 9, 0)
        val weeks = MonthGridBuilder.build(LocalDate(2026, 12, 20), Sydney, blocks, actions, categories, now)
        assertEquals(LocalDate(2026, 11, 30), weeks.first().first().date)
        assertEquals(LocalDate(2027, 1, 3), weeks.last().last().date)
        val days = weeks.flatten().associateBy { it.date }
        assertTrue(!days.getValue(LocalDate(2026, 11, 30)).inMonth)
        val monday = days.getValue(WeekStart)
        close(21.75, monday.hours)
        close(sqrt(21.75 / 24), monday.sizeFraction)
        close(1.0, monday.slices.sumOf { it.share })
        assertEquals(4, monday.slices.size)
        assertTrue(days.getValue(LocalDate(2026, 12, 16)).isToday)
        assertTrue(days.getValue(LocalDate(2026, 12, 17)).isFuture)
        close(0.0, days.getValue(LocalDate(2026, 12, 17)).sizeFraction)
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
        assertEquals("no change", Format.signedHours(deltas.getValue(health.id).hoursDelta))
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
        assertEquals("0 min", Format.hours(0.0))
        assertEquals("21 h 45 min", Format.hours(21.75))
        assertEquals("45 min", Format.hours(0.75))
        assertEquals("30 h", Format.hours(29.9999))
        assertEquals("21:45", Format.clock(21.75))
        assertEquals("0:05", Format.clock(5 / 60.0))
        assertEquals("−45 min", Format.signedHours(-0.75))
        assertEquals("0%", Format.percent(0.0))
        assertEquals("+1 h 30 min", Format.signedHours(1.5))
        assertEquals("0 pp", Format.signedPoints(0.04))
        assertEquals("37 min", Format.minutes(37.4166))
        assertEquals("-", Format.minutes(null))
    }
}
