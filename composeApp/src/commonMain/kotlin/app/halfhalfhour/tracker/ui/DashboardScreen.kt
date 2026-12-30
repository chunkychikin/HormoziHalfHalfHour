package app.halfhalfhour.tracker.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.halfhalfhour.tracker.calc.ActionRow
import app.halfhalfhour.tracker.calc.Comparison
import app.halfhalfhour.tracker.calc.DashboardModels
import app.halfhalfhour.tracker.calc.Format
import app.halfhalfhour.tracker.calc.Insight
import app.halfhalfhour.tracker.calc.Insights
import app.halfhalfhour.tracker.calc.SleepNight
import app.halfhalfhour.tracker.calc.SleepStats
import app.halfhalfhour.tracker.calc.TimeMath
import app.halfhalfhour.tracker.calc.TimeSpread
import app.halfhalfhour.tracker.calc.WeekSummary
import app.halfhalfhour.tracker.calc.WeekSummaryCalculator
import app.halfhalfhour.tracker.data.SleepRatingRepository
import app.halfhalfhour.tracker.data.TrackerStore
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private val CHART_HEIGHT = 160.dp
private val TREND_POINT_WIDTH = 56.dp
private const val TREND_WEEKS_BEFORE_SCROLL = 12

private val RING_SIZE = 220.dp
private const val RING_TEXT_WIDTH = 0.52f

/**
 * The selected week at a glance (DASH-01..11): what to do about it, where the time went, then two
 * key figures. Everything else is folded away underneath.
 */
@Composable
fun DashboardScreen(
    data: TrackerData,
    ratings: Map<LocalDate, Int>,
    now: Instant,
    tz: TimeZone,
    sleepRepository: SleepRatingRepository,
    showMessage: (String) -> Unit,
    onLog: () -> Unit,
) {
    val today = now.toLocalDateTime(tz).date
    val weeks = remember(data.blocks, today) { DashboardModels.weeks(data.blocks, today) }
    var weekStart by remember { mutableStateOf(TimeMath.weekStartOf(today)) }
    var trends by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PeriodPicker(weeks, weekStart, trends, today, onWeek = { weekStart = it; trends = false }, onTrends = { trends = true })
        if (trends) TrendsSection(data, weeks, tz) else WeekSection(data, ratings, weekStart, now, tz, sleepRepository, showMessage, onLog)
    }
}

/** One control for the period: every logged week, or the trend across all of them (DASH-01). */
@Composable
private fun PeriodPicker(
    weeks: List<LocalDate>,
    selected: LocalDate,
    trends: Boolean,
    today: LocalDate,
    onWeek: (LocalDate) -> Unit,
    onTrends: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val thisWeek = TimeMath.weekStartOf(today)
    fun label(w: LocalDate) = if (w == thisWeek) "This week, ${Labels.week(w)}" else Labels.week(w)
    Box {
        FilledTonalButton(onClick = { open = true }) {
            Text(if (trends) "All weeks" else label(selected), Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Down, contentDescription = "Change period", Modifier.size(18.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("All weeks") }, onClick = { onTrends(); open = false })
            HorizontalDivider()
            weeks.forEach { w ->
                DropdownMenuItem(text = { Text(label(w)) }, onClick = { onWeek(w); open = false })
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
    onLog: () -> Unit,
) {
    val summary = remember(data, weekStart, now) {
        WeekSummaryCalculator.summarize(weekStart, data.blocks, data.categories, data.actions, now, tz)
    }
    val previous = remember(data, weekStart, now) {
        Comparison.samePointLastWeek(weekStart, data.blocks, data.categories, data.actions, now, tz)
    }
    val insight = remember(summary, previous) { Insights.pick(summary, previous) }

    InsightCard(insight, summary.isWeekOver, onLog)
    if (summary.totalHours > 0.0) {
        Split(summary)
        KeyStats(summary)
    }
    Column {
        if (summary.totalHours > 0.0) {
            Foldable("Compared with last week") { ComparedRows(summary, previous) }
            Foldable("By day") { DayBars(summary) }
            Foldable("Top actions") { TopActions(summary) }
        }
        Foldable("Sleep") { SleepSection(data, ratings, weekStart, tz, sleepRepository, showMessage) }
    }
}

/** The one thing to take away from the week (DASH-09). */
@Composable
private fun InsightCard(insight: Insight, isWeekOver: Boolean, onLog: () -> Unit) {
    val before = if (isWeekOver) "the week before" else "at this point last week"
    fun mostly(top: ActionRow?) = top?.let { " Biggest one: ${it.action.name}, ${Format.hours(it.hours)}." }.orEmpty()
    val (label, text) = when (insight) {
        Insight.NothingLogged -> "Get started" to if (isWeekOver) "Nothing was logged this week." else "Nothing logged this week yet. Start with what you're doing now."
        is Insight.LeaksUp -> "Work on this" to
            "Leaks are ${Format.percent(insight.share)} of your logged time, up from ${Format.percent(insight.previousShare)} $before.${mostly(insight.top)}"
        is Insight.LeaksDown -> "Going well" to
            "Leaks are down to ${Format.percent(insight.share)} of your logged time, from ${Format.percent(insight.previousShare)} $before."
        is Insight.LeaksHigh -> "Work on this" to "Leaks are ${Format.percent(insight.share)} of your logged time.${mostly(insight.top)}"
        is Insight.HighOutput -> "Going well" to "${insight.focus.action.name} is your top focus, with ${Format.hours(insight.focus.hours)} logged."
        Insight.KeepLogging -> "Keep going" to "Log a few more blocks to see where your time goes."
    }
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(text, style = MaterialTheme.typography.titleMedium)
            if (insight == Insight.NothingLogged && !isWeekOver) Button(onClick = onLog, Modifier.padding(top = 8.dp)) { Text("Log now") }
        }
    }
}

/** Where the time went: the ring with its biggest slice in the middle, and a key (DASH-03). */
@Composable
private fun Split(summary: WeekSummary) {
    val split = remember(summary) { DashboardModels.categorySplit(summary) }
    val top = split.slices.first()
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.size(RING_SIZE).semantics(mergeDescendants = true) { }, contentAlignment = Alignment.Center) {
            SplitRing(split.slices, Modifier.fillMaxSize())
            // Very large text does not fit in the ring; the key below says the same.
            if (LocalDensity.current.fontScale < STACK_FONT_SCALE) Column(Modifier.width(RING_SIZE * RING_TEXT_WIDTH), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(Format.percent(top.share), style = MaterialTheme.typography.headlineMedium)
                Text(top.category.name, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            split.slices.forEach { s ->
                EndsRow {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CategoryDot(s.category)
                        Spacer(Modifier.width(8.dp))
                        Text(s.category.name)
                    }
                    Text(Format.percent(s.share))
                }
            }
        }
    }
}

/** Two figures, kept small: how much leaked and how much of the week is covered (DASH-02, DASH-08). */
@Composable
private fun KeyStats(s: WeekSummary) {
    val logged = if (s.isWeekOver) "${Format.percent(s.pctOfWeekLogged)} of the week" else "${Format.percent(s.pctOfElapsedLogged)} of the week so far"
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Stat("Leaks", Format.hours(s.leakHours), "${Format.percent(s.leakPctOfLogged)} of logged time", Modifier.weight(1f))
        Stat("Logged", Format.hours(s.totalHours), logged, Modifier.weight(1f))
    }
}

@Composable
private fun Stat(label: String, value: String, note: String, modifier: Modifier) {
    Card(modifier.fillMaxHeight()) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleMedium)
            Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A section that starts closed, so the first screen stays simple (DASH-11). */
@Composable
private fun Foldable(title: String, content: @Composable () -> Unit) {
    var open by remember { mutableStateOf(false) }
    HorizontalDivider()
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button) { open = !open }
            .semantics { heading(); stateDescription = if (open) "Open" else "Closed" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, Modifier.weight(1f), style = sectionStyle())
        Icon(Icons.Down, contentDescription = null, Modifier.rotate(if (open) 180f else 0f))
    }
    if (open) Column(Modifier.padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
}

/** Time per category and its change since the same point last week (DASH-05, DASH-10). */
@Composable
private fun ComparedRows(summary: WeekSummary, previous: WeekSummary) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    if (previous.totalHours <= 0.0) {
        Text("Nothing was logged by this point last week.", color = quiet)
        return
    }
    val deltas = remember(summary, previous) { DashboardModels.deltasByCategory(summary, previous) }
    Text(
        if (summary.isWeekOver) "Against the whole week before." else "Against the same point last week.",
        style = MaterialTheme.typography.bodySmall,
        color = quiet,
    )
    summary.categoryRows.forEach { row ->
        EndsRow {
            Text(row.category.name)
            Text("${Format.hours(row.totalHours)} (${Format.signedHours(deltas[row.category.id]?.hoursDelta ?: 0.0)})", color = quiet)
        }
    }
}

@Composable
private fun TopActions(summary: WeekSummary) {
    summary.topActions.forEachIndexed { i, row ->
        EndsRow {
            Text("${i + 1}. ${row.action.name}")
            Text("${Format.hours(row.hours)} · ${Format.percent(row.pctOfLogged)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SectionTitle(text: String) = Text(text, Modifier.semantics { heading() }, style = sectionStyle())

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
