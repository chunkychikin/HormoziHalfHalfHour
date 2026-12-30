package app.halfhalfhour.tracker.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.halfhalfhour.tracker.calc.MonthGridBuilder
import app.halfhalfhour.tracker.calc.TimeMath
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/** How much time the logging screen shows at once. */
private enum class LogView(val label: String) { DAY("Day"), WEEK("Week"), MONTH("Month") }

/** Where time is logged (LOG-12): one place with Day, Week and Month views. Opens on today. */
@Composable
fun LogScreen(
    data: TrackerData,
    now: Instant,
    tz: TimeZone,
    controller: LogController,
    showMessage: (String) -> Unit,
    onEditOptions: () -> Unit,
) {
    val today = now.toLocalDateTime(tz).date
    var view by remember { mutableStateOf(LogView.DAY) }
    var date by remember { mutableStateOf(today) }
    var settingsOpen by remember { mutableStateOf(false) }
    val weekStart = TimeMath.weekStartOf(date)

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            ViewPicker(view) { view = it }
            Spacer(Modifier.weight(1f))
            if (date != today) TextButton(onClick = { date = today }) { Text("Today") }
            IconButton(onClick = { settingsOpen = true }) { Icon(Icons.Settings, contentDescription = "Logging settings") }
        }
        PeriodHeader(
            title = when (view) {
                LogView.DAY -> if (date == today) "Today, ${Labels.day(date)}" else Labels.day(date)
                LogView.WEEK -> Labels.week(weekStart)
                LogView.MONTH -> Labels.month(date)
            },
            unit = view.label.lowercase(),
            hasNext = when (view) {
                LogView.DAY -> date < today
                LogView.WEEK -> weekStart < TimeMath.weekStartOf(today)
                LogView.MONTH -> MonthGridBuilder.monthStart(date) < MonthGridBuilder.monthStart(today)
            },
            onPrevious = { date = date.minus(1, view.step) },
            onNext = { date = date.plus(1, view.step).coerceAtMost(today) },
        )
        when (view) {
            LogView.DAY -> DayView(date, data, now, tz, controller, showMessage, onEditOptions)
            LogView.WEEK -> WeekView(weekStart, data, now, tz, controller, showMessage, onEditOptions)
            LogView.MONTH -> MonthView(date, data, now, tz) { date = it; view = LogView.DAY }
        }
    }
    if (settingsOpen) {
        FullScreenDialog("Logging settings", onClose = { settingsOpen = false }) {
            LinkRow(EDIT_ACTIONS, Icons.Edit, "Add, rename, reorder, recolour or delete", onClick = onEditOptions)
            HorizontalDivider()
            Text("Block length", style = MaterialTheme.typography.bodyLarge)
            Text("Each block is ${data.settings.slotMinutes} minutes.", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private val LogView.step: DateTimeUnit.DateBased
    get() = when (this) {
        LogView.DAY -> DateTimeUnit.DAY
        LogView.WEEK -> DateTimeUnit.WEEK
        LogView.MONTH -> DateTimeUnit.MONTH
    }

@Composable
private fun ViewPicker(selected: LogView, onPick: (LogView) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        FilledTonalButton(onClick = { open = true }) {
            Text(selected.label)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Down, contentDescription = "Change view", Modifier.size(18.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            LogView.entries.forEach { v ->
                DropdownMenuItem(
                    text = { Text(v.label) },
                    trailingIcon = { if (v == selected) Icon(Icons.Check, contentDescription = "Selected") },
                    onClick = { onPick(v); open = false },
                )
            }
        }
    }
}

@Composable
private fun PeriodHeader(title: String, unit: String, hasNext: Boolean, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious) { Icon(Icons.Previous, contentDescription = "Previous $unit") }
        Text(title, Modifier.weight(1f).semantics { heading() }, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
        IconButton(onClick = onNext, enabled = hasNext) { Icon(Icons.Next, contentDescription = "Next $unit") }
    }
}
