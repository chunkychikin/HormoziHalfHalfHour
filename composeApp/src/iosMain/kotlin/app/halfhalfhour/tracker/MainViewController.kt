package app.halfhalfhour.tracker

import androidx.compose.ui.window.ComposeUIViewController
import app.halfhalfhour.tracker.data.TrackerPersistence
import app.halfhalfhour.tracker.db.SqlPersistence
import app.halfhalfhour.tracker.db.iosDriver
import org.koin.dsl.module
import platform.UIKit.UIViewController

private val iosModule = module {
    single<TrackerPersistence> { SqlPersistence(iosDriver()) }
    single<ReminderScheduler> { IosReminderScheduler() }
}

@Suppress("FunctionName", "unused")
fun MainViewController(): UIViewController {
    initKoin(iosModule)
    return ComposeUIViewController { App() }
}
