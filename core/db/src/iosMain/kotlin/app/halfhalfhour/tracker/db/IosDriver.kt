package app.halfhalfhour.tracker.db

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver

/** The app's SQLite database on iOS, kept in the app's private storage. */
fun iosDriver(name: String = "tracker.db"): SqlDriver = NativeSqliteDriver(TrackerDatabase.Schema, name)
