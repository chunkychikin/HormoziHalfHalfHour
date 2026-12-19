package app.halfhalfhour.tracker.db

import app.cash.sqldelight.db.SqlDriver
import app.halfhalfhour.tracker.data.TrackerPersistence
import app.halfhalfhour.tracker.data.TrackerSnapshot
import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.ActionId
import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.CategoryId
import app.halfhalfhour.tracker.model.Settings
import app.halfhalfhour.tracker.model.TimeBlock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.time.Instant
import app.halfhalfhour.tracker.db.Action as ActionRow
import app.halfhalfhour.tracker.db.Category as CategoryRow

/** Saves the tracker in SQLite through SQLDelight. The driver is made per platform. */
class SqlPersistence(driver: SqlDriver) : TrackerPersistence {
    private val db = TrackerDatabase(driver)
    private val q = db.trackerQueries

    override fun load(): TrackerSnapshot = TrackerSnapshot(
        categories = q.allCategories().executeAsList().map { it.toModel() },
        actions = q.allActions().executeAsList().map { it.toModel() },
        blocks = q.allBlocks().executeAsList().map {
            TimeBlock(
                LocalDate.parse(it.local_date), it.start_minute.toInt(), it.duration_minutes.toInt(),
                Instant.fromEpochMilliseconds(it.start_instant), ActionId(it.primary_action_id), it.note,
            )
        },
        settings = settingsFrom(q.allSettings().executeAsList().associate { it.key to it.value_ }),
        sleepRatings = q.allSleepRatings().executeAsList().associate { LocalDate.parse(it.wake_date) to it.quality.toInt() },
    )

    override fun saveSleepRating(wakeDate: LocalDate, quality: Int?) {
        val _ = if (quality == null) q.deleteSleepRating(wakeDate.toString()) else q.upsertSleepRating(wakeDate.toString(), quality.toLong())
    }

    override fun saveCategory(category: Category) {
        val _ = q.upsertCategory(
            CategoryRow(
                category.id.value, category.name, category.colorHex, category.description, category.isLeak.bit,
                category.priority.toLong(), category.archived.bit, category.createdByUser.bit,
            ),
        )
    }

    override fun deleteCategory(id: CategoryId) {
        val _ = q.deleteCategory(id.value)
    }

    override fun saveAction(action: Action) {
        val _ = q.upsertAction(
            ActionRow(
                action.id.value, action.name, action.categoryId.value, action.isSleep.bit, action.isFavourite.bit,
                action.priority.toLong(), action.archived.bit, action.createdByUser.bit,
            ),
        )
    }

    override fun deleteAction(id: ActionId) {
        val _ = q.deleteAction(id.value)
    }

    override fun saveBlock(block: TimeBlock, updatedAt: Instant) {
        val _ = q.upsertBlock(
            block.localDate.toString(), block.startMinute.toLong(), block.durationMinutes.toLong(),
            block.startInstant.toEpochMilliseconds(), block.actionId.value, block.note, updatedAt.toEpochMilliseconds(),
        )
    }

    override fun deleteBlock(startInstant: Instant) {
        val _ = q.deleteBlock(startInstant.toEpochMilliseconds())
    }

    override fun saveSettings(settings: Settings) = q.transaction {
        settingsToRows(settings).forEach { (k, v) -> q.upsertSetting(k, v) }
    }

    override fun transaction(body: () -> Unit) = q.transaction { body() }

    companion object {
        const val SLOT_MINUTES = "slot_minutes"
        const val REMINDER_GAP_HOURS = "reminder_gap_hours"
        const val SLEEP_WINDOW = "sleep_window"

        fun settingsToRows(s: Settings): Map<String, String> = mapOf(
            SLOT_MINUTES to s.slotMinutes.toString(),
            REMINDER_GAP_HOURS to s.reminderGapHours.toString(),
            SLEEP_WINDOW to "${s.sleepWindowStart}-${s.sleepWindowEnd}",
        )

        /** Missing or unreadable keys fall back to the defaults. */
        fun settingsFrom(rows: Map<String, String>): Settings {
            val d = Settings()
            val window = rows[SLEEP_WINDOW]?.split('-')?.takeIf { it.size == 2 }
                ?.let { (a, b) -> runCatching { LocalTime.parse(a) to LocalTime.parse(b) }.getOrNull() }
            return runCatching {
                Settings(
                    slotMinutes = rows[SLOT_MINUTES]?.toIntOrNull() ?: d.slotMinutes,
                    reminderGapHours = rows[REMINDER_GAP_HOURS]?.toIntOrNull() ?: d.reminderGapHours,
                    sleepWindowStart = window?.first ?: d.sleepWindowStart,
                    sleepWindowEnd = window?.second ?: d.sleepWindowEnd,
                )
            }.getOrDefault(d)
        }
    }
}

private val Boolean.bit: Long get() = if (this) 1L else 0L
private val Long.flag: Boolean get() = this != 0L

private fun CategoryRow.toModel() = Category(
    CategoryId(id), name, color_hex, description, is_leak.flag, priority.toInt(), archived.flag, created_by_user.flag,
)

private fun ActionRow.toModel() = Action(
    ActionId(id), name, CategoryId(category_id), is_sleep.flag, is_favourite.flag, priority.toInt(), archived.flag, created_by_user.flag,
)
