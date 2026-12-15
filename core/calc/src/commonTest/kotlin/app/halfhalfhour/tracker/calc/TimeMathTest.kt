package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.model.ActionId
import app.halfhalfhour.tracker.testing.Fixtures.Sydney
import app.halfhalfhour.tracker.testing.Fixtures.instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class TimeMathTest {
    private fun hm(minute: Int) = minute / 60 to minute % 60

    @Test fun TIME_01_weeks_start_on_monday() {
        assertEquals(LocalDate(2026, 12, 14), TimeMath.weekStartOf(LocalDate(2026, 12, 16)))
        assertEquals(LocalDate(2026, 12, 14), TimeMath.weekStartOf(LocalDate(2026, 12, 14)))
        assertEquals(LocalDate(2026, 12, 14), TimeMath.weekStartOf(LocalDate(2026, 12, 20)))
    }

    @Test fun TIME_02_normal_day_has_96_quarter_hour_slots() {
        val slots = TimeMath.slotsFor(LocalDate(2026, 12, 15), Sydney, 15)
        assertEquals(96, slots.size)
        assertEquals(0, slots.first().startMinute)
        assertEquals(23 * 60 + 45, slots.last().startMinute)
    }

    @Test fun TIME_03_dst_start_day_has_92_slots() {
        val slots = TimeMath.slotsFor(LocalDate(2026, 10, 4), Sydney, 15)
        assertEquals(92, slots.size)
        assertEquals(emptyList(), slots.filter { it.startMinute in (2 * 60) until (3 * 60) }.map { hm(it.startMinute) })
    }

    @Test fun TIME_04_dst_end_day_has_100_slots_with_repeated_hour() {
        val slots = TimeMath.slotsFor(LocalDate(2026, 4, 5), Sydney, 15)
        assertEquals(100, slots.size)
        val twoAm = slots.filter { it.startMinute == 2 * 60 }
        assertEquals(2, twoAm.size)
        assertNotEquals(twoAm[0].startInstant, twoAm[1].startInstant)
        assertEquals(slots.size, slots.map { it.startInstant }.toSet().size)
    }

    @Test fun TIME_05_week_length_follows_dst() {
        assertEquals(168.0, TimeMath.weekHours(LocalDate(2026, 12, 14), Sydney))
        assertEquals(167.0, TimeMath.weekHours(LocalDate(2026, 9, 28), Sydney))
        assertEquals(169.0, TimeMath.weekHours(LocalDate(2026, 3, 30), Sydney))
    }

    @Test fun TIME_06_midnight_block_belongs_to_the_day_it_starts() {
        val block = TimeMath.blockAt(instant(LocalDate(2026, 12, 20), 23, 45), Sydney, 15, ActionId(1))
        assertEquals(LocalDate(2026, 12, 20), block.localDate)
        assertEquals(23 * 60 + 45, block.startMinute)
        assertEquals(6, TimeMath.dayIndex(LocalDate(2026, 12, 14), block.localDate))
        assertEquals(LocalDate(2026, 12, 14), TimeMath.weekStartOf(block.localDate))
    }

    @Test fun TIME_07_current_slot() {
        val slot = TimeMath.currentSlot(instant(LocalDate(2026, 12, 15), 9, 17), Sydney, 15)
        assertEquals(9 * 60 + 15, slot.startMinute)
        assertEquals(LocalDate(2026, 12, 15), slot.localDate)
    }

    @Test fun TIME_08_slot_length_is_a_setting() {
        assertEquals(48, TimeMath.slotsFor(LocalDate(2026, 12, 15), Sydney, 30).size)
    }
}
