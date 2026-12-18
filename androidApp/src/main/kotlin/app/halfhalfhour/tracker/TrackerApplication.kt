package app.halfhalfhour.tracker

import android.app.Application
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import app.halfhalfhour.tracker.data.TrackerPersistence
import app.halfhalfhour.tracker.db.SqlPersistence
import app.halfhalfhour.tracker.db.TrackerDatabase
import org.koin.dsl.module

class TrackerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val app = this
        initKoin(
            module {
                single<TrackerPersistence> { SqlPersistence(AndroidSqliteDriver(TrackerDatabase.Schema, app, "tracker.db")) }
                single { AndroidReminderScheduler(app) }
                single<ReminderScheduler> { get<AndroidReminderScheduler>() }
            },
        )
    }
}
