package app.halfhalfhour.tracker.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.halfhalfhour.tracker.calc.Format
import app.halfhalfhour.tracker.calc.MonthDay
import app.halfhalfhour.tracker.calc.MonthGridBuilder
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/**
 * The month as a calendar of dots (LOG-14). Each dot is that day's pie: a bigger dot means more
 * time logged, and its colours show where the time went. Tap a day to open it.
 */
@Composable
fun MonthView(month: LocalDate, data: TrackerData, now: Instant, tz: TimeZone, onOpenDay: (LocalDate) -> Unit) {
    val weeks = remember(month, data, now) { MonthGridBuilder.build(month, tz, data.blocks, data.actions, data.categories, now) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row {
            weeks.first().forEach { day ->
                Text(
                    Labels.weekday(day.date),
                    Modifier.weight(1f),
                    softWrap = false,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        weeks.forEach { week ->
            Row { week.forEach { day -> MonthCell(day, Modifier.weight(1f)) { onOpenDay(day.date) } } }
        }
        Text(
            "A bigger dot means more time logged.",
            Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(Modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            data.categories.filterNot { it.archived }.forEach { c ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryDot(c)
                    Spacer(Modifier.width(8.dp))
                    Text(c.name, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun MonthCell(day: MonthDay, modifier: Modifier, onTap: () -> Unit) {
    if (!day.inMonth) {
        Spacer(modifier)
        return
    }
    val description = "${Labels.day(day.date)}, ${if (day.hours > 0.0) "${Format.hours(day.hours)} logged" else "nothing logged"}"
    val primary = MaterialTheme.colorScheme.primary
    Column(
        modifier
            .alpha(if (day.isFuture) 0.45f else 1f)
            .clickable(enabled = !day.isFuture, onClickLabel = "Open this day", role = Role.Button, onClick = onTap)
            .semantics(mergeDescendants = true) { contentDescription = if (day.isToday) "$description, today" else description }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            day.date.day.toString(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
            color = if (day.isToday) primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            Modifier.padding(2.dp).fillMaxWidth().aspectRatio(1f)
                .border(if (day.isToday) 2.dp else 1.dp, if (day.isToday) primary else MaterialTheme.colorScheme.outlineVariant, CircleShape)
                .padding(3.dp),
        ) { DayDot(day, Modifier.fillMaxSize()) }
    }
}
