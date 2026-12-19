package app.halfhalfhour.tracker.data

import app.halfhalfhour.tracker.calc.WeekSummaryCalculator
import app.halfhalfhour.tracker.model.ActionId
import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.CategoryId
import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.Settings
import app.halfhalfhour.tracker.model.TimeBlock
import app.halfhalfhour.tracker.testing.Fixtures
import app.halfhalfhour.tracker.testing.Fixtures.Sydney
import app.halfhalfhour.tracker.testing.Fixtures.instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class BlockLoggerTest {
    private val day = LocalDate(2026, 12, 15)
    private val now = instant(day, 9, 17)
    private val store = Fixtures.seededStore(now)
    private val logger = BlockLogger(store) { Sydney }
    private fun action(name: String) = Fixtures.actionNamed(store.allActions(), name)
    private fun today() = store.blocksBetween(day, day.plus(1, DateTimeUnit.DAY))
    private fun slots(fromHour: Int, fromMinute: Int, count: Int): List<Instant> =
        (0 until count).map { instant(day, fromHour, fromMinute) + (it * Fixtures.SLOT_MINUTES).minutes }

    @Test fun LOG_02_log_one_block() {
        assertEquals(1, logger.log(slots(9, 0, 1), action("Work").id).getOrThrow())
        val b = today().single()
        assertEquals(9 * 60, b.startMinute)
        assertEquals(Fixtures.SLOT_MINUTES, b.durationMinutes)
        assertEquals(action("Work").id, b.actionId)
    }

    @Test fun LOG_03_logging_over_a_block_replaces_it() {
        assertEquals(1, logger.log(slots(9, 0, 1), action("Work").id).getOrThrow())
        assertEquals(1, logger.log(slots(9, 0, 1), action("Doomscroll").id).getOrThrow())
        assertEquals(listOf(action("Doomscroll").id), today().map { it.actionId })
    }

    @Test fun LOG_04_range_fill_logs_8_blocks() {
        assertEquals(8, logger.log(slots(7, 0, 8), action("Sleep").id).getOrThrow())
        assertEquals(8, today().size)
        assertTrue(today().all { it.actionId == action("Sleep").id })
        assertEquals(8 * 60 + 45, today().last().startMinute)
    }

    @Test fun future_slot_is_refused() {
        val r = logger.log(slots(9, 30, 1), action("Work").id)
        assertIs<DataError.FutureBlock>(r.exceptionOrNull())
        assertTrue(today().isEmpty())
    }

    @Test fun LOG_08_clear_drops_total_by_one_slot() {
        assertEquals(2, logger.log(slots(8, 0, 2), action("Work").id).getOrThrow())
        fun total() = WeekSummaryCalculator.summarize(
            Fixtures.WeekStart, store.blocksBetween(Fixtures.WeekStart, Fixtures.WeekStart.plus(7, DateTimeUnit.DAY)),
            store.allCategories(), store.allActions(), now, Sydney,
        ).totalHours
        val before = total()
        assertEquals(1, logger.clear(slots(8, 0, 1) + slots(6, 0, 1)).getOrThrow())
        assertEquals(Fixtures.SLOT_MINUTES / 60.0, before - total(), 1e-9)
        assertEquals(1, today().size)
    }

    @Test fun store_writes_through_and_reloads() {
        val disk = RecordingPersistence()
        val first = TrackerStore(Fixtures.fixedClock(now), disk)
        assertTrue(first.seedIfEmpty())
        val sleep = first.allActions().first { it.isSleep }
        assertEquals(4, BlockLogger(first) { Sydney }.log(slots(7, 0, 4), sleep.id).getOrThrow())
        first.updateSettings(Settings(reminderGapHours = 3))
        assertEquals(2, disk.transactions.size) // the seed and the range

        val second = TrackerStore(Fixtures.fixedClock(now), disk)
        assertTrue(!second.seedIfEmpty())
        assertEquals(first.allCategories(), second.allCategories())
        assertEquals(4, second.blocksBetween(day, day.plus(1, DateTimeUnit.DAY)).size)
        assertEquals(3, second.currentSettings().reminderGapHours)
        val added = second.addAction("Guitar", second.allCategories().first().id).getOrThrow()
        assertTrue(first.allActions().none { it.id == added.id })
        assertTrue(second.allActions().count { it.id == added.id } == 1)
    }
}

/** Stores rows in maps, like a database would, and counts transactions. */
class RecordingPersistence : TrackerPersistence {
    val categories = linkedMapOf<CategoryId, Category>()
    val actions = linkedMapOf<ActionId, Action>()
    val blocks = linkedMapOf<Instant, TimeBlock>()
    var settings = Settings()
    val ratings = linkedMapOf<LocalDate, Int>()
    val transactions = mutableListOf<Unit>()

    override fun load() = TrackerSnapshot(categories.values.toList(), actions.values.toList(), blocks.values.toList(), settings, ratings.toMap())
    override fun saveCategory(category: Category) { categories[category.id] = category }
    override fun deleteCategory(id: CategoryId) { categories.remove(id) }
    override fun saveAction(action: Action) { actions[action.id] = action }
    override fun deleteAction(id: ActionId) { actions.remove(id) }
    override fun saveBlock(block: TimeBlock, updatedAt: Instant) { blocks[block.startInstant] = block }
    override fun deleteBlock(startInstant: Instant) { blocks.remove(startInstant) }
    override fun saveSettings(settings: Settings) { this.settings = settings }
    override fun saveSleepRating(wakeDate: LocalDate, quality: Int?) { if (quality == null) ratings.remove(wakeDate) else ratings[wakeDate] = quality }
    override fun transaction(body: () -> Unit) { transactions += Unit; body() }
}

class SleepRatingTest {
    private val day = LocalDate(2026, 12, 15)
    private val disk = RecordingPersistence()
    private val store = TrackerStore(Fixtures.fixedClock(instant(day, 9, 0)), disk)

    @Test fun SLEEP_06_rating_is_optional_and_reloads() {
        store.rateSleep(day, 4).getOrThrow()
        assertEquals(mapOf(day to 4), TrackerStore(Fixtures.fixedClock(instant(day, 9, 0)), disk).currentSleepRatings())
        store.rateSleep(day, null).getOrThrow()
        assertTrue(store.currentSleepRatings().isEmpty())
        assertIs<DataError.Invalid>(store.rateSleep(day, 6).exceptionOrNull())
    }
}
