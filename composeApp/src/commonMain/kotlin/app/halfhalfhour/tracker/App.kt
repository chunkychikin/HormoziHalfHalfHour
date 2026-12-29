package app.halfhalfhour.tracker

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import app.halfhalfhour.tracker.data.SettingsRepository
import app.halfhalfhour.tracker.data.SleepRatingRepository
import app.halfhalfhour.tracker.ui.DashboardScreen
import app.halfhalfhour.tracker.ui.EditOptionsScreen
import app.halfhalfhour.tracker.ui.Icons
import app.halfhalfhour.tracker.ui.LogController
import app.halfhalfhour.tracker.ui.OptionsController
import app.halfhalfhour.tracker.ui.SettingsScreen
import app.halfhalfhour.tracker.ui.TodayScreen
import app.halfhalfhour.tracker.ui.WeekScreen
import app.halfhalfhour.tracker.ui.rememberNow
import app.halfhalfhour.tracker.ui.rememberTrackerData
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import org.koin.compose.koinInject

private enum class Tab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Clock),
    WEEK("Week", Icons.Grid),
    DASHBOARD("Dashboard", Icons.Chart),
    SETTINGS("Settings", Icons.Settings),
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
        var tab by remember { mutableStateOf(Tab.TODAY) }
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
                            onClick = { tab = t },
                            icon = { Icon(t.icon, contentDescription = null) },
                            label = { Text(t.label) },
                        )
                    }
                }
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (tab) {
                    Tab.TODAY -> TodayScreen(data, now, tz, controller, showMessage, openOptions)
                    Tab.WEEK -> WeekScreen(data, now, tz, controller, showMessage, openOptions)
                    Tab.DASHBOARD -> DashboardScreen(data, ratings, now, tz, sleepRepository, showMessage, openOptions)
                    Tab.SETTINGS -> SettingsScreen(data.settings, tz, settingsRepository, scheduler, coordinator)
                }
            }
        }
        if (editingOptions) EditOptionsScreen(data, optionsController, onClose = { editingOptions = false })
    }
}
