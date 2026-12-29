package app.halfhalfhour.tracker.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.halfhalfhour.tracker.calc.CategoryDelta
import app.halfhalfhour.tracker.calc.Comparison
import app.halfhalfhour.tracker.calc.DashboardModels
import app.halfhalfhour.tracker.calc.Format
import app.halfhalfhour.tracker.calc.SleepNight
import app.halfhalfhour.tracker.calc.SleepStats
import app.halfhalfhour.tracker.calc.TimeMath
import app.halfhalfhour.tracker.calc.TimeSpread
import app.halfhalfhour.tracker.calc.WeekSummary
import app.halfhalfhour.tracker.calc.WeekSummaryCalculator
import app.halfhalfhour.tracker.data.SleepRatingRepository
import app.halfhalfhour.tracker.data.TrackerStore
import app.halfhalfhour.tracker.model.CategoryId
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private val CHART_HEIGHT = 160.dp
private val TREND_POINT_WIDTH = 56.dp
private const val TREND_WEEKS_BEFORE_SCROLL = 12

/** Weekly dashboard (DASH-01..07) and sleep panel (SLEEP-01..06), with a Week / Trends switch. */
@Composable
fun DashboardScreen(
    data: TrackerData,
    ratings: Map<LocalDate, Int>,
    now: Instant,
    tz: TimeZone,
    sleepRepository: SleepRatingRepository,
    showMessage: (String) -> Unit,
    onEditOptions: () -> Unit,
) {
    val today = now.toLocalDateTime(tz).date
    val weeks = remember(data.blocks, today) { DashboardModels.weeks(data.blocks, today) }
    var weekStart by remember { mutableStateOf(TimeMath.weekStartOf(today)) }
    var trends by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        EndsRow {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !trends, onClick = { trends = false }, label = { Text("Week") })
                FilterChip(selected = trends, onClick = { trends = true }, label = { Text("Trends") })
            }
            TextButton(onClick = onEditOptions) { Text(EDIT_ACTIONS) }
        }
        if (trends) {
            TrendsSection(data, weeks, tz)
        } else {
            WeekPicker(weeks, weekStart, today) { weekStart = it }
            WeekSection(data, ratings, weekStart, now, tz, sleepRepository, showMessage)
        }
    }
}

@Composable
private fun WeekPicker(weeks: List<LocalDate>, selected: LocalDate, today: LocalDate, onPick: (LocalDate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val thisWeek = TimeMath.weekStartOf(today)
    fun label(w: LocalDate) = if (w == thisWeek) "This week (${Labels.day(w)})" else "Week of ${Labels.day(w)}"
    Box {
        OutlinedButton(onClick = { open = true }) {
            Text(label(selected), Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Down, contentDescription = null, Modifier.size(18.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            weeks.forEach { w ->
                DropdownMenuItem(text = { Text(label(w)) }, onClick = { onPick(w); open = false })
            }
        }
    }
}

@Composable
private fun WeekSection(
    data: TrackerData,
    ratings: Map<LocalDate, Int>,
    weekStart: LocalDate,
    now: Instant,
    tz: TimeZone,
    sleepRepository: SleepRatingRepository,
    showMessage: (String) -> Unit,
) {
    val summary = remember(data, weekStart, now) {
        WeekSummaryCalculator.summarize(weekStart, data.blocks, data.categories, data.actions, now, tz)
    }
    val previous = remember(data, weekStart, now) {
        WeekSummaryCalculator.summarize(DashboardModels.previousWeek(weekStart), data.blocks, data.categories, data.actions, now, tz)
    }
    val deltas = remember(summary, previous) { DashboardModels.deltasByCategory(summary, previous) }

    val leakDelta = remember(summary, previous) { DashboardModels.leakDelta(summary, previous) }

    Headlines(summary, leakDelta)
    SectionTitle("Where the time went")
    CategoryBars(summary, deltas, hasPrevious = previous.totalHours > 0.0)
    SectionTitle("By day (hours:minutes)")
    DayBars(summary)
    SectionTitle("Top actions")
    summary.topActions.forEachIndexed { i, row ->
        EndsRow {
            Text("${i + 1}. ${row.action.name}")
            Text("${Format.hours(row.hours)} · ${Format.percent(row.pctOfLogged)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (summary.topActions.isEmpty()) Text("Nothing logged this week yet.")
    HorizontalDivider()
    SleepSection(data, ratings, weekStart, tz, sleepRepository, showMessage)
}

@Composable
private fun SectionTitle(text: String) = Text(text, Modifier.semantics { heading() }, style = sectionStyle())

/** Leads with time logged and how much of it leaked (DASH-02, DASH-08). Shares shown together use the same basis. */
@Composable
private fun Headlines(s: WeekSummary, leakDelta: Double?) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Logged", style = MaterialTheme.typography.labelLarge)
                Text(Format.hours(s.totalHours), style = MaterialTheme.typography.displaySmall)
                if (s.isWeekOver) {
                    Text("${Format.percent(s.pctOfWeekLogged)} of the week. ${Format.hours(s.unloggedHours)} not logged.")
                } else {
                    Text("${Format.percent(s.pctOfElapsedLogged)} of the week so far. ${Format.hours(s.unloggedHours)} not logged.")
                    Text(
                        "${Format.percent(s.pctOfWeekLogged)} of the full ${Format.hours(s.weekHours)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = quiet,
                    )
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text("Leaks", style = MaterialTheme.typography.labelLarge)
                Text("${Format.hours(s.leakHours)}, ${Format.percent(s.leakPctOfLogged)} of logged time", style = MaterialTheme.typography.titleMedium)
                if (leakDelta != null) {
                    Text("vs last week: ${Format.signedHours(leakDelta)}", style = MaterialTheme.typography.bodyMedium, color = quiet)
                }
            }
        }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Top category" to s.topCategory?.name, "Top action" to s.topAction?.name).forEach { (label, value) ->
                Card(Modifier.weight(1f).fillMaxHeight()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(label, style = MaterialTheme.typography.labelMedium)
                        Text(value ?: Format.NONE, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

/** A labelled bar per category with time logged, biggest first (DASH-03), with its change since last week (DASH-05). */
@Composable
private fun CategoryBars(summary: WeekSummary, deltas: Map<CategoryId, CategoryDelta>, hasPrevious: Boolean) {
    val split = remember(summary) { DashboardModels.categorySplit(summary) }
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    if (split.bars.isNotEmpty()) Text("Share of logged time", style = MaterialTheme.typography.bodySmall, color = quiet)
    split.bars.forEach { bar ->
        val d = deltas[bar.category.id]
        Column(Modifier.semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            EndsRow {
                Text(bar.category.name, style = MaterialTheme.typography.bodyLarge)
                Text("${Format.hours(bar.hours)} · ${Format.percent(bar.pctOfLogged)}", style = MaterialTheme.typography.bodyLarge)
            }
            SplitBar(bar, Modifier.fillMaxWidth().height(12.dp))
            if (hasPrevious && d != null) {
                Text(
                    "vs last week: ${Format.signedHours(d.hoursDelta)}, ${Format.signedPoints(d.pctPointsOfLoggedDelta)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = quiet,
                )
            }
        }
    }
    if (split.empty.isNotEmpty()) {
        Text("Nothing logged in: ${split.empty.joinToString { it.name }}", style = MaterialTheme.typography.bodySmall, color = quiet)
    }
    if (!hasPrevious) Text("No data last week to compare.", style = MaterialTheme.typography.bodySmall, color = quiet)
}

@Composable
private fun DayBars(summary: WeekSummary) {
    val bars = remember(summary) { DashboardModels.dayBars(summary) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        bars.forEach { bar ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(Format.clock(bar.totalHours), softWrap = false, style = MaterialTheme.typography.labelSmall)
                StackedBar(bar, Modifier.fillMaxWidth().height(CHART_HEIGHT).semantics {
                    contentDescription = "${Labels.day(bar.date)}: ${Format.hours(bar.totalHours)}"
                })
                Text(Labels.weekday(bar.date), softWrap = false, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun TrendsSection(data: TrackerData, weeks: List<LocalDate>, tz: TimeZone) {
    val chart = remember(data, weeks) {
        val points = Comparison.trend(weeks.last(), weeks.first(), data.blocks, data.categories, data.actions, tz)
        DashboardModels.trend(points, data.categories)
    }
    SectionTitle("Hours per week by category")
    Text("Highest point: ${Format.hours(chart.maxHours)}", style = MaterialTheme.typography.bodySmall)
    val scroll = chart.weeks.size > TREND_WEEKS_BEFORE_SCROLL
    val chartModifier = if (scroll) Modifier.width(TREND_POINT_WIDTH * chart.weeks.size) else Modifier.fillMaxWidth()
    Column(if (scroll) Modifier.horizontalScroll(rememberScrollState(Int.MAX_VALUE)) else Modifier) {
        TrendLines(chart, MaterialTheme.colorScheme.outlineVariant, chartModifier.height(CHART_HEIGHT).padding(8.dp))
        Row(chartModifier) {
            chart.weeks.forEach { w ->
                Text(Labels.dayShort(w), Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
    chart.series.forEach { s ->
        EndsRow {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryDot(s.category)
                Spacer(Modifier.width(8.dp))
                Text(s.category.name)
            }
            Text("latest ${Format.hours(s.hours.lastOrNull() ?: 0.0)}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SleepSection(
    data: TrackerData,
    ratings: Map<LocalDate, Int>,
    weekStart: LocalDate,
    tz: TimeZone,
    sleepRepository: SleepRatingRepository,
    showMessage: (String) -> Unit,
) {
    val nights = remember(data, ratings, weekStart) {
        SleepStats.nights(TimeMath.weekDays(weekStart), data.blocks, data.actions, tz, ratings)
    }
    val week = remember(nights) { SleepStats.week(nights) }
    SectionTitle("Sleep")
    Text(
        "Average night: ${week.averageHours?.let(Format::hours) ?: Format.NONE} · Quality: ${week.averageQuality?.let { Format.decimals(it, 1) } ?: Format.NONE}",
        style = MaterialTheme.typography.bodyMedium,
    )
    Text("Bedtime: ${spreadText(week.bedTimes)}", style = MaterialTheme.typography.bodyMedium)
    Text("Wake time: ${spreadText(week.wakeTimes)}", style = MaterialTheme.typography.bodyMedium)
    if (nights.isEmpty()) Text("No sleep logged this week.", style = MaterialTheme.typography.bodySmall)
    nights.forEach { night -> NightRow(night) { q -> sleepRepository.rateSleep(night.wakeDate, q).exceptionOrNull()?.message?.let(showMessage) } }
}

private fun spreadText(s: TimeSpread?): String =
    s?.let { "average ${Labels.time(it.average)}, varies by ${Format.minutes(it.stdDevMinutes)}" } ?: Format.NONE

@Composable
private fun NightRow(night: SleepNight, onRate: (Int?) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(Labels.day(night.wakeDate), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(Format.hours(night.hours), style = MaterialTheme.typography.bodyLarge)
        }
        val naps = if (night.napCount > 0) " · ${night.napCount} nap(s) not counted" else ""
        Text("${Labels.time(night.bedTime)}–${Labels.time(night.wakeTime)}$naps", style = MaterialTheme.typography.bodySmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Quality", style = MaterialTheme.typography.labelMedium)
            TrackerStore.SLEEP_QUALITY.forEach { q ->
                val chosen = night.quality == q
                TextButton(
                    onClick = { onRate(if (chosen) null else q) },
                    modifier = Modifier.widthIn(min = 48.dp).heightIn(min = 48.dp).semantics {
                        contentDescription = if (chosen) "Quality $q, selected. Tap to clear" else "Rate quality $q"
                    },
                ) { Icon(if (q <= (night.quality ?: 0)) Icons.StarFilled else Icons.Star, contentDescription = null) }
            }
        }
    }
}
