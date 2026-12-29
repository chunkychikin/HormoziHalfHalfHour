package app.halfhalfhour.tracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.halfhalfhour.tracker.calc.DayTimeline
import app.halfhalfhour.tracker.calc.TimeMath
import app.halfhalfhour.tracker.calc.TimelineRow
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

private const val CONTEXT_ROWS_ABOVE_NOW = 3

/**
 * The day as a list of slots (LOG-01..05, LOG-08). Tap a slot to log it. Long-press starts a
 * range: drag, or tap another slot, to extend it (tap works without dragging, SC 2.5.7).
 */
@Composable
fun TodayScreen(
    data: TrackerData,
    now: Instant,
    tz: TimeZone,
    controller: LogController,
    showMessage: (String) -> Unit,
    onEditOptions: () -> Unit,
) {
    val today = now.toLocalDateTime(tz).date
    var date by remember { mutableStateOf(today) }
    val rows = remember(date, data, now) {
        DayTimeline.build(date, tz, data.settings.slotMinutes, data.blocks, data.actions, data.categories, now)
    }
    var anchor by remember(date) { mutableStateOf<Int?>(null) }
    var end by remember(date) { mutableStateOf<Int?>(null) }
    var rangeMode by remember(date) { mutableStateOf(false) }
    var pickerOpen by remember { mutableStateOf(false) }
    val selected = remember(rows, anchor, end) {
        val a = anchor
        if (a == null) emptyList() else DayTimeline.range(rows, a, end ?: a)
    }
    val selectedStarts = remember(selected) { selected.map { it.slot.startInstant }.toSet() }
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(date) { listState.scrollToItem(DayTimeline.scrollTarget(rows, CONTEXT_ROWS_ABOVE_NOW)) }

    fun reset() {
        anchor = null; end = null; rangeMode = false; pickerOpen = false
    }
    fun startRange(i: Int) {
        if (rows[i].isFuture) return
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        anchor = i; end = i; rangeMode = true
    }
    fun tap(i: Int) {
        if (rows[i].isFuture) return
        if (rangeMode) {
            end = i
        } else {
            anchor = i; end = i; pickerOpen = true
        }
    }

    Column(Modifier.fillMaxSize()) {
        DayHeader(date, today, onDate = { date = it; reset() })
        Box(Modifier.weight(1f)) {
            SlotList(rows, listState, selectedStarts, onTap = ::tap, onStartRange = ::startRange, onDragTo = { i ->
                if (rangeMode) { end = i }
            })
        }
        if (rangeMode) {
            SelectionBar(
                count = selected.size,
                onCancel = ::reset,
                onLog = { if (selected.isNotEmpty()) pickerOpen = true },
            )
        }
    }

    if (pickerOpen && selected.isNotEmpty()) {
        val first = selected.first()
        val firstIndex = rows.indexOf(first)
        val fallback = remember(data, date) { DayTimeline.lastActionBefore(data.blocks, rows.first().slot.startInstant, data.actions) }
        val range = TimeMath.rangeLabel(first.slot, selected.last().slot, tz)
        ActionPickerSheet(
            data = data,
            time = if (selected.size == 1) range else "$range, ${Labels.blocks(selected.size)}",
            previous = DayTimeline.previousAction(rows, firstIndex, fallback),
            canClear = selected.any { it.block != null },
            onPick = { action ->
                controller.log(selected.map { it.slot.startInstant }, action)?.let(showMessage)
                reset()
            },
            onClear = {
                controller.clear(selected.map { it.slot.startInstant })?.let(showMessage)
                reset()
            },
            onToggleFavourite = { controller.toggleFavourite(it)?.let(showMessage) },
            onEditOptions = onEditOptions,
            onDismiss = { if (rangeMode) { pickerOpen = false } else { reset() } },
        )
    }
}

@Composable
private fun DayHeader(date: LocalDate, today: LocalDate, onDate: (LocalDate) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { onDate(date.minus(1, DateTimeUnit.DAY)) }) {
                Icon(Icons.Previous, contentDescription = null)
                Text("Prev")
            }
        Text(
            if (date == today) "Today, ${Labels.day(date)}" else Labels.day(date),
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
        )
        if (date != today) TextButton(onClick = { onDate(today) }) { Text("Today") }
        TextButton(onClick = { onDate(date.plus(1, DateTimeUnit.DAY)) }, enabled = date < today) {
                Text("Next")
                Icon(Icons.Next, contentDescription = null)
            }
    }
}

@Composable
private fun SlotList(
    rows: List<TimelineRow>,
    listState: LazyListState,
    selected: Set<Instant>,
    onTap: (Int) -> Unit,
    onStartRange: (Int) -> Unit,
    onDragTo: (Int) -> Unit,
) {
    val currentStart by rememberUpdatedState(onStartRange)
    val currentDrag by rememberUpdatedState(onDragTo)
    fun indexAt(y: Float): Int? =
        listState.layoutInfo.visibleItemsInfo.firstOrNull { y >= it.offset && y < it.offset + it.size }?.index
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().pointerInput(rows) {
            detectDragGesturesAfterLongPress(
                onDragStart = { offset -> indexAt(offset.y)?.let(currentStart) },
                onDrag = { change, _ -> indexAt(change.position.y)?.let(currentDrag) },
            )
        },
    ) {
        itemsIndexed(rows, key = { _, r -> r.slot.startInstant.toEpochMilliseconds() }) { i, row ->
            SlotRow(row, row.slot.startInstant in selected, onTap = { onTap(i) }, onStartRange = { onStartRange(i) })
        }
    }
}

@Composable
private fun SlotRow(row: TimelineRow, isSelected: Boolean, onTap: () -> Unit, onStartRange: () -> Unit) {
    val colors = row.category?.let { categoryColors(it) }
    val emptyFill = MaterialTheme.colorScheme.surfaceVariant
    val outline = when {
        isSelected -> MaterialTheme.colorScheme.tertiary
        row.isCurrent -> MaterialTheme.colorScheme.primary
        else -> Color.Transparent
    }
    val description = buildString {
        append(row.slot.label)
        append(", ")
        append(row.action?.name ?: "empty")
        if (row.isCurrent) append(", now")
        if (isSelected) append(", selected")
    }
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .alpha(if (row.isFuture) 0.45f else 1f)
            .clickable(enabled = !row.isFuture, onClickLabel = "Log this block", onClick = onTap)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                if (!row.isFuture) {
                    customActions = listOf(CustomAccessibilityAction("Select a range from here") { onStartRange(); true })
                }
            }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            row.slot.label,
            // Grows with the text size, so large text still fits on one line.
            Modifier.width(with(LocalDensity.current) { 52.sp.toDp() }),
            softWrap = false,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (row.slot.isHourStart) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(vertical = 2.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors?.fill ?: emptyFill)
                .border(if (outline == Color.Transparent) 0.dp else 3.dp, outline, RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (row.isRunStart) row.action?.name.orEmpty() else "",
                    modifier = Modifier.weight(1f),
                    color = colors?.text ?: MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (row.isCurrent) Text("Now", style = MaterialTheme.typography.labelSmall, color = colors?.text ?: MaterialTheme.colorScheme.primary)
                if (isSelected) {
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Check, contentDescription = null, Modifier.size(18.dp), tint = colors?.text ?: MaterialTheme.colorScheme.tertiary)
                }
            }
        }
    }
}

@Composable
private fun SelectionBar(count: Int, onCancel: () -> Unit, onLog: () -> Unit) {
    Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("${Labels.blocks(count)} selected. Drag or tap to extend.", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onCancel) { Text("Cancel") }
            Button(onClick = onLog, enabled = count > 0) { Text("Log") }
        }
    }
}
