package app.halfhalfhour.tracker.data

import app.halfhalfhour.tracker.calc.TimeMath
import app.halfhalfhour.tracker.testing.Fixtures
import app.halfhalfhour.tracker.testing.ok
import app.halfhalfhour.tracker.testing.Fixtures.Sydney
import app.halfhalfhour.tracker.testing.Fixtures.instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class BlockRulesTest {
    private val day = LocalDate(2026, 12, 15)
    private val now = instant(day, 9, 17)
    private val store = Fixtures.seededStore(now)
    private val work = Fixtures.actionNamed(store.allActions(), "Work")
    private val doom = Fixtures.actionNamed(store.allActions(), "Doomscroll")
    private fun blocksToday() = store.blocksBetween(day, day.plus(1, DateTimeUnit.DAY))

    @Test fun TIME_09_time_zone_change_keeps_history() {
        val block = TimeMath.blockAt(instant(day, 9, 0), Sydney, 15, work.id)
        store.putBlock(block).ok()
        // The device moves to London: stored blocks keep their local date, time and instant.
        val london = TimeZone.of("Europe/London")
        val stored = blocksToday().single()
        assertEquals(day, stored.localDate)
        assertEquals(9 * 60, stored.startMinute)
        assertEquals(block.startInstant, stored.startInstant)
        assertTrue(stored.startInstant.toLocalDateTime(london).hour != 9)
    }

    @Test fun TIME_10_no_logging_in_the_future() {
        val current = TimeMath.blockAt(instant(day, 9, 15), Sydney, 15, work.id)
        assertTrue(store.putBlock(current).isSuccess)
        val future = TimeMath.blockAt(instant(day, 9, 30), Sydney, 15, work.id)
        assertIs<DataError.FutureBlock>(store.putBlock(future).exceptionOrNull())
    }

    @Test fun one_block_per_start_instant() {
        val at = instant(day, 9, 0)
        store.putBlock(TimeMath.blockAt(at, Sydney, 15, work.id)).ok()
        store.putBlock(TimeMath.blockAt(at, Sydney, 15, doom.id)).ok()
        assertEquals(listOf(doom.id), blocksToday().map { it.actionId })
    }
}
