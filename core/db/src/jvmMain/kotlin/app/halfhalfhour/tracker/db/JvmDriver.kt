package app.halfhalfhour.tracker.db

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.util.Properties

/** A SQLite driver for the JVM (tests). [url] is e.g. "jdbc:sqlite:/path/tracker.db". */
fun jvmDriver(url: String = JdbcSqliteDriver.IN_MEMORY): SqlDriver =
    JdbcSqliteDriver(url, Properties(), TrackerDatabase.Schema)
