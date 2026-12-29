package app.halfhalfhour.tracker.db

import app.halfhalfhour.tracker.data.BlockLogger
import app.halfhalfhour.tracker.data.MoveDirection
import app.halfhalfhour.tracker.data.TrackerStore
import app.halfhalfhour.tracker.model.Settings
import app.halfhalfhour.tracker.testing.Fixtures
import app.halfhalfhour.tracker.testing.Fixtures.Sydney
import app.halfhalfhour.tracker.testing.Fixtures.instant
import app.halfhalfhour.tracker.testing.ok
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class SqlPersistenceTest {
    private val file = File.createTempFile("tracker", ".db").also { it.delete() }
    private val url = "jdbc:sqlite:${file.absolutePath}"
    private val day = LocalDate(2026, 12, 15)
    private val now = instant(day, 9, 17)

    @AfterTest fun cleanUp() { file.delete() }

    /** Opens the database file the way the app does on each launch. */
    private fun open(): TrackerStore {
        val driver = jvmDriver(url)
        return TrackerStore(Fixtures.fixedClock(now), SqlPersistence(driver))
    }

    @Test fun LOG_10_data_survives_restart() {
        val first = open()
        assertTrue(first.seedIfEmpty())
        val sleep = first.allActions().first { it.isSleep }
        val starts = (0 until 8).map { instant(day, 7, 0) + (it * Fixtures.SLOT_MINUTES).minutes }
        assertEquals(8, BlockLogger(first) { Sydney }.log(starts, sleep.id).getOrThrow())
        first.clearBlock(starts.last()).ok()
        val doom = first.allActions().first { it.name == "Doomscroll" }
        first.updateAction(doom.copy(isFavourite = true)).ok()
        first.archiveAction(first.allActions().first { it.name == "Ps5" }.id).ok()
        first.rateSleep(day, 3).ok()
        first.updateSettings(Settings(reminderGapHours = 3, sleepWindowStart = LocalTime(22, 30), sleepWindowEnd = LocalTime(6, 45)))

        val second = open()
        assertFalse(second.seedIfEmpty())
        assertEquals(first.allCategories(), second.allCategories())
        assertEquals(first.allActions(), second.allActions())
        val today = { s: TrackerStore -> s.blocksBetween(day, day.plus(1, DateTimeUnit.DAY)) }
        assertEquals(today(first), today(second))
        assertEquals(7, today(second).size)
        assertEquals(first.currentSettings(), second.currentSettings())
        assertEquals(mapOf(day to 3), second.currentSleepRatings())
        val added = second.addAction("Guitar", second.allCategories().first().id).getOrThrow()
        assertTrue(first.allActions().none { it.id == added.id })
    }

    @Test fun CAT_18_order_survives_restart() {
        val first = open().also { it.seedIfEmpty() }
        first.moveAction(first.allActions().first { it.name == "Social" }.id, MoveDirection.UP).ok()
        first.moveCategory(first.allCategories()[1].id, MoveDirection.UP).ok()
        val second = open()
        assertEquals(first.allCategories(), second.allCategories())
        assertEquals("Health & Recovery", second.allCategories().first().name)
        assertEquals(first.activeActions(), second.activeActions())
    }

    @Test fun replacing_a_block_keeps_one_row() {
        val store = open().also { it.seedIfEmpty() }
        val logger = BlockLogger(store) { Sydney }
        val at = listOf(instant(day, 9, 0))
        logger.log(at, store.allActions().first { it.name == "Work" }.id).ok()
        logger.log(at, store.allActions().first { it.name == "Doomscroll" }.id).ok()
        val reopened = open()
        assertEquals(listOf("Doomscroll"), reopened.blocksBetween(day, day.plus(1, DateTimeUnit.DAY)).map { b ->
            reopened.allActions().first { it.id == b.actionId }.name
        })
    }

    @Test fun unreadable_settings_fall_back_to_defaults() {
        assertEquals(Settings(), SqlPersistence.settingsFrom(mapOf("slot_minutes" to "7", "sleep_window" to "nope")))
        assertEquals(Settings(), SqlPersistence.settingsFrom(SqlPersistence.settingsToRows(Settings())))
    }
}
