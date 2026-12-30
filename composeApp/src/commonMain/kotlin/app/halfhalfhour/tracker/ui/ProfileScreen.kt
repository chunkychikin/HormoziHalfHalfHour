package app.halfhalfhour.tracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp

/** Shown in App details. Keep in step with versionName in androidApp/build.gradle.kts. */
const val APP_VERSION: String = "0.1.0"

/**
 * The admin area (PROF-01): who is using the app, app settings, log out and app details.
 * There are no accounts yet, so the name and picture are placeholders and Log out is off.
 */
@Composable
fun ProfileScreen(appSettings: @Composable () -> Unit) {
    var settingsOpen by remember { mutableStateOf(false) }
    var detailsOpen by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(Modifier.padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(72.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Person, contentDescription = "Profile picture", Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer) }
            Spacer(Modifier.width(16.dp))
            Column {
                Text("Your name", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                Text("Not signed in", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        HorizontalDivider()
        LinkRow("Settings", Icons.Settings, "Reminders and quiet hours") { settingsOpen = true }
        LinkRow("App details", Icons.Info, "Version and legal") { detailsOpen = true }
        LinkRow("Log out", Icons.LogOut, "Available once accounts are added", enabled = false) {}
    }
    if (settingsOpen) FullScreenDialog("Settings", onClose = { settingsOpen = false }) { appSettings() }
    if (detailsOpen) {
        FullScreenDialog("App details", onClose = { detailsOpen = false }) {
            Text("Half Half Hour Tracker", style = sectionStyle())
            Detail("Version", APP_VERSION)
            HorizontalDivider()
            Detail("Privacy policy", "Not published yet")
            Detail("Terms of use", "Not published yet")
        }
    }
}

@Composable
private fun Detail(label: String, value: String) {
    EndsRow {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
