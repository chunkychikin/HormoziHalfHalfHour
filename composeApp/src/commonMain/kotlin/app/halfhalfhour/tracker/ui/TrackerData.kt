package app.halfhalfhour.tracker.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.halfhalfhour.tracker.data.TrackerStore
import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.Settings
import app.halfhalfhour.tracker.model.TimeBlock
import kotlinx.coroutines.delay
import org.koin.compose.koinInject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Everything the screens read, kept up to date from the store. */
data class TrackerData(
    val categories: List<Category>,
    val actions: List<Action>,
    val blocks: List<TimeBlock>,
    val settings: Settings,
)

@Composable
fun rememberTrackerData(store: TrackerStore = koinInject()): TrackerData {
    val categories by store.categories.collectAsState(store.allCategories())
    val actions by store.actions.collectAsState(store.allActions())
    val blocks by store.blocks.collectAsState(emptyList())
    val settings by store.settings.collectAsState(store.currentSettings())
    return TrackerData(categories, actions, blocks, settings)
}

/** The current time, refreshed every [every] so the "now" slot moves on its own. */
@Composable
fun rememberNow(clock: Clock = koinInject(), every: kotlin.time.Duration = 30.seconds): Instant {
    var now by remember { mutableStateOf(clock.now()) }
    LaunchedEffect(clock) {
        while (true) {
            delay(every)
            now = clock.now()
        }
    }
    return now
}
