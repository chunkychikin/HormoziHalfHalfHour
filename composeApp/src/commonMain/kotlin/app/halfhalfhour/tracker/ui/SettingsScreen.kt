package app.halfhalfhour.tracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.halfhalfhour.tracker.ReminderCoordinator
import app.halfhalfhour.tracker.ReminderPermission
import app.halfhalfhour.tracker.ReminderScheduler
import app.halfhalfhour.tracker.calc.TimeMath
import app.halfhalfhour.tracker.data.SettingsRepository
import app.halfhalfhour.tracker.model.Settings
import kotlinx.datetime.TimeZone

private val GAP_HOURS = 1..12

/** Reminder status and the few settings Phase 2 needs (REM-05). */
@Composable
fun SettingsScreen(
    settings: Settings,
    tz: TimeZone,
    repository: SettingsRepository,
    scheduler: ReminderScheduler,
    coordinator: ReminderCoordinator,
) {
    val permission by scheduler.permission.collectAsState()
    val next by coordinator.nextReminder.collectAsState()
    LaunchedEffect(Unit) { scheduler.refreshPermission() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Reminders", style = MaterialTheme.typography.titleLarge)
        val window = "${settings.sleepWindowStart}–${settings.sleepWindowEnd}"
        when (permission) {
            ReminderPermission.GRANTED -> {
                Text("On. One nudge after ${settings.reminderGapHours} h with nothing logged, never during $window.")
                next?.let { Text("Next reminder: ${Labels.instant(it, tz)}", style = MaterialTheme.typography.bodyMedium) }
            }
            else -> {
                Text("Off. Notifications are not allowed for this app.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = scheduler::requestPermission) { Text("Turn on reminders") }
                    TextButton(onClick = scheduler::openSystemSettings) { Text("System settings") }
                }
            }
        }
        Stepper(
            label = "Remind after",
            value = "${settings.reminderGapHours} h",
            canDecrease = settings.reminderGapHours > GAP_HOURS.first,
            canIncrease = settings.reminderGapHours < GAP_HOURS.last,
            onDecrease = { repository.updateSettings(settings.copy(reminderGapHours = settings.reminderGapHours - 1)) },
            onIncrease = { repository.updateSettings(settings.copy(reminderGapHours = settings.reminderGapHours + 1)) },
        )

        HorizontalDivider()
        Text("Sleep window", style = MaterialTheme.typography.titleLarge)
        Text("No reminders between these times.", style = MaterialTheme.typography.bodyMedium)
        val step = settings.slotMinutes
        Stepper(
            label = "Starts",
            value = settings.sleepWindowStart.toString(),
            onDecrease = { repository.updateSettings(settings.copy(sleepWindowStart = TimeMath.shiftTime(settings.sleepWindowStart, -step))) },
            onIncrease = { repository.updateSettings(settings.copy(sleepWindowStart = TimeMath.shiftTime(settings.sleepWindowStart, step))) },
        )
        Stepper(
            label = "Ends",
            value = settings.sleepWindowEnd.toString(),
            onDecrease = { repository.updateSettings(settings.copy(sleepWindowEnd = TimeMath.shiftTime(settings.sleepWindowEnd, -step))) },
            onIncrease = { repository.updateSettings(settings.copy(sleepWindowEnd = TimeMath.shiftTime(settings.sleepWindowEnd, step))) },
        )

        HorizontalDivider()
        Text("Blocks", style = MaterialTheme.typography.titleLarge)
        Text("Each block is ${settings.slotMinutes} minutes.", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Stepper(
    label: String,
    value: String,
    canDecrease: Boolean = true,
    canIncrease: Boolean = true,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        OutlinedButton(onClick = onDecrease, enabled = canDecrease, modifier = Modifier.semantics { contentDescription = "Decrease $label" }) { Text("−") }
        Text(value, Modifier.widthIn(min = 72.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = onIncrease, enabled = canIncrease, modifier = Modifier.semantics { contentDescription = "Increase $label" }) { Text("+") }
    }
}
