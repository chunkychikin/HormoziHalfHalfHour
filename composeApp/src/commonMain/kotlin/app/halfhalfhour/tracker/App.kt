package app.halfhalfhour.tracker

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import app.halfhalfhour.tracker.data.SettingsRepository
import app.halfhalfhour.tracker.data.SleepRatingRepository
import app.halfhalfhour.tracker.ui.AppSettings
import app.halfhalfhour.tracker.ui.DashboardScreen
import app.halfhalfhour.tracker.ui.EditOptionsScreen
import app.halfhalfhour.tracker.ui.Icons
import app.halfhalfhour.tracker.ui.LogController
import app.halfhalfhour.tracker.ui.LogScreen
import app.halfhalfhour.tracker.ui.OptionsController
import app.halfhalfhour.tracker.ui.ProfileScreen
import app.halfhalfhour.tracker.ui.rememberNow
import app.halfhalfhour.tracker.ui.rememberTrackerData
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import org.koin.compose.koinInject

private enum class Tab(val label: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", Icons.Chart),
    NEW("New", Icons.Plus),
    PROFILE("Profile", Icons.Person),
}

/** Root UI. Call [initKoin] before showing it. */
@Composable
fun App() {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
        val tz: TimeZone = koinInject()
        val controller: LogController = koinInject()
        val optionsController: OptionsController = koinInject()
        val settingsRepository: SettingsRepository = koinInject()
        val scheduler: ReminderScheduler = koinInject()
        val coordinator: ReminderCoordinator = koinInject()
        val sleepRepository: SleepRatingRepository = koinInject()
        val ratings by sleepRepository.sleepRatings.collectAsState(sleepRepository.currentSleepRatings())
        val data = rememberTrackerData()
        val now = rememberNow()
        var tab by remember { mutableStateOf(Tab.DASHBOARD) }
        // Counts taps on New, so each one opens a fresh logging screen on today.
        var logVisit by remember { mutableStateOf(0) }
        val openLog = { logVisit++; tab = Tab.NEW }
        var editingOptions by remember { mutableStateOf(false) }
        val openOptions = { editingOptions = true }
        val snackbar = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val showMessage: (String) -> Unit = { msg -> scope.launch { snackbar.showSnackbar(msg) } }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                NavigationBar {
                    Tab.entries.forEach { t ->
                        NavigationBarItem(
                            selected = tab == t,
                            onClick = { if (t == Tab.NEW) openLog() else tab = t },
                            icon = { if (t == Tab.NEW) NewIcon() else Icon(t.icon, contentDescription = null) },
                            label = { Text(t.label) },
                        )
                    }
                }
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (tab) {
                    Tab.DASHBOARD -> DashboardScreen(data, ratings, now, tz, sleepRepository, showMessage, onLog = openLog)
                    Tab.NEW -> key(logVisit) { LogScreen(data, now, tz, controller, showMessage, openOptions) }
                    Tab.PROFILE -> ProfileScreen { AppSettings(data.settings, tz, settingsRepository, scheduler, coordinator) }
                }
            }
        }
        if (editingOptions) EditOptionsScreen(data, optionsController, onClose = { editingOptions = false })
    }
}

/** The logging button stands out from the other two tabs. */
@Composable
private fun NewIcon() {
    // The circle is drawn past a normal icon's space, so the label lines up with the other tabs.
    Box(Modifier.size(24.dp).requiredSize(36.dp).background(MaterialTheme.colorScheme.primary, CircleShape), contentAlignment = Alignment.Center) {
        Icon(Icons.Plus, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
    }
}
