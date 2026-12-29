package app.halfhalfhour.tracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.halfhalfhour.tracker.calc.DayTimeline
import app.halfhalfhour.tracker.calc.TimeMath
import app.halfhalfhour.tracker.calc.TimelineRow
import app.halfhalfhour.tracker.calc.WeekGridBuilder
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

private val HOUR_COLUMN = 40.dp
private val CELL_HEIGHT = 24.dp

/** The week as a 7-column grid, one row per slot (LOG-09). Tap a cell to log or change it. */
@Composable
fun WeekScreen(
    data: TrackerData,
    now: Instant,
    tz: TimeZone,
    controller: LogController,
    showMessage: (String) -> Unit,
    onEditOptions: () -> Unit,
) {
    val today = now.toLocalDateTime(tz).date
    val thisWeek = TimeMath.weekStartOf(today)
    var weekStart by remember { mutableStateOf(thisWeek) }
    val grid = remember(weekStart, data, now) {
        WeekGridBuilder.build(weekStart, tz, data.settings.slotMinutes, data.blocks, data.actions, data.categories, now)
    }
    var picked by remember { mutableStateOf<Pair<Int, TimelineRow>?>(null) }
    val listState = rememberLazyListState()
    LaunchedEffect(weekStart) {
        val todayIndex = TimeMath.dayIndex(weekStart, today)
        if (todayIndex != null) listState.scrollToItem(DayTimeline.scrollTarget(grid.column(todayIndex), leadRows = 8))
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { weekStart = weekStart.minus(TimeMath.DAYS_PER_WEEK, DateTimeUnit.DAY) }) {
                Icon(Icons.Previous, contentDescription = null)
                Text("Prev")
            }
            Text("Week of ${Labels.day(weekStart)}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            if (weekStart != thisWeek) TextButton(onClick = { weekStart = thisWeek }) { Text("This week") }
            TextButton(
                onClick = { weekStart = weekStart.plus(TimeMath.DAYS_PER_WEEK, DateTimeUnit.DAY) },
                enabled = weekStart < thisWeek,
            ) {
                Text("Next")
                Icon(Icons.Next, contentDescription = null)
            }
        }
        Row(Modifier.fillMaxWidth().padding(end = 4.dp)) {
            Box(Modifier.width(HOUR_COLUMN))
            grid.days.forEach { day ->
                Text(
                    Labels.dayShort(day),
                    Modifier.weight(1f),
                    softWrap = false,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (day == today) FontWeight.Bold else FontWeight.Normal,
                    color = if (day == today) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        LazyColumn(Modifier.weight(1f).padding(end = 4.dp), state = listState) {
            items(grid.rows, key = { it.startMinute }) { gridRow ->
                Row(Modifier.fillMaxWidth().height(CELL_HEIGHT)) {
                    Text(
                        if (gridRow.isHourStart) gridRow.label else "",
                        Modifier.width(HOUR_COLUMN).padding(start = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    gridRow.cells.forEachIndexed { dayIndex, cell ->
                        WeekCell(cell, Modifier.weight(1f)) { cell?.let { picked = dayIndex to it } }
                    }
                }
            }
        }
    }

    picked?.let { (dayIndex, cell) ->
        val column = grid.column(dayIndex)
        val index = column.indexOfFirst { it.slot.startInstant == cell.slot.startInstant }
        val fallback = DayTimeline.lastActionBefore(data.blocks, column.first().slot.startInstant, data.actions)
        ActionPickerSheet(
            data = data,
            time = "${Labels.day(cell.slot.localDate)}, ${TimeMath.rangeLabel(cell.slot, cell.slot, tz)}",
            previous = DayTimeline.previousAction(column, index, fallback),
            canClear = cell.block != null,
            onPick = { action ->
                controller.log(listOf(cell.slot.startInstant), action)?.let(showMessage)
                picked = null
            },
            onClear = {
                controller.clear(listOf(cell.slot.startInstant))?.let(showMessage)
                picked = null
            },
            onToggleFavourite = { controller.toggleFavourite(it)?.let(showMessage) },
            onEditOptions = onEditOptions,
            onDismiss = { picked = null },
        )
    }
}

@Composable
private fun WeekCell(cell: TimelineRow?, modifier: Modifier, onTap: () -> Unit) {
    if (cell == null) {
        // A wall-clock time that does not exist that day (daylight saving starts).
        Box(modifier.padding(0.5.dp).background(MaterialTheme.colorScheme.outlineVariant))
        return
    }
    val colors = cell.category?.let { categoryColors(it) }
    val description = "${Labels.day(cell.slot.localDate)} ${cell.slot.label}, ${cell.action?.name ?: "empty"}"
    Box(
        modifier
            .padding(0.5.dp)
            .alpha(if (cell.isFuture) 0.4f else 1f)
            .background(colors?.fill ?: MaterialTheme.colorScheme.surfaceVariant)
            .clickable(enabled = !cell.isFuture, onClick = onTap)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (cell.isRunStart && cell.action != null) {
            Text(
                WeekGridBuilder.shortLabel(cell.action!!.name),
                Modifier.padding(horizontal = 2.dp),
                fontSize = 9.sp,
                lineHeight = 10.sp,
                maxLines = 1,
                color = colors?.text ?: MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
