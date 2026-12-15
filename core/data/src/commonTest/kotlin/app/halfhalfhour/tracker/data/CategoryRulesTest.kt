package app.halfhalfhour.tracker.data

import app.halfhalfhour.tracker.calc.TimeMath
import app.halfhalfhour.tracker.calc.WeekSummaryCalculator
import app.halfhalfhour.tracker.testing.Fixtures
import app.halfhalfhour.tracker.testing.Fixtures.Sydney
import app.halfhalfhour.tracker.testing.Fixtures.WeekStart
import app.halfhalfhour.tracker.testing.Fixtures.instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class CategoryRulesTest {
    private val now = instant(LocalDate(2026, 12, 21), 0, 0)
    private val store = Fixtures.seededStore(now)

    private fun loadFixtureWeek() = Fixtures.weekBlocks(store.allActions()).forEach { store.putBlock(it).getOrThrow() }

    private fun summary() = WeekSummaryCalculator.summarize(
        WeekStart, store.blocksBetween(WeekStart, LocalDate(2026, 12, 21)),
        store.allCategories(), store.allActions(), now, Sydney,
    )

    private fun action(name: String) = Fixtures.actionNamed(store.allActions(), name)
    private fun category(name: String) = Fixtures.categoryNamed(store.allCategories(), name)

    @Test fun CAT_01_seeds_load_once() {
        assertEquals(5, store.allCategories().size)
        assertEquals(25, store.allActions().size)
        assertFalse(store.seedIfEmpty())
        assertEquals(5, store.allCategories().size)
        assertEquals(25, store.allActions().size)
        assertTrue(action("Sleep").isSleep)
        assertTrue(category("Low-Leverage / Leaks").isLeak)
    }

    @Test fun CAT_02_rename_keeps_history() {
        loadFixtureWeek()
        val before = summary()
        store.updateAction(action("Doomscroll").copy(name = "Scrolling")).getOrThrow()
        val after = summary()
        assertEquals(before.totalHours, after.totalHours)
        assertEquals(before.categoryRows.map { it.totalHours }, after.categoryRows.map { it.totalHours })
        assertEquals("Scrolling", after.topAction?.name)
    }

    @Test fun CAT_03_moving_an_action_moves_its_history() {
        loadFixtureWeek()
        store.updateAction(action("Ps5").copy(categoryId = category("Life / Admin").id)).getOrThrow()
        val rows = summary().categoryRows.associate { it.category.name to it.totalHours }
        assertEquals(12.0, rows["Low-Leverage / Leaks"])
        assertEquals(2.25, rows["Life / Admin"])
    }

    @Test fun CAT_04_user_can_add_category_and_action() {
        val creative = store.addCategory("Creative", "#E9D5FF").getOrThrow()
        val guitar = store.addAction("Guitar", creative.id).getOrThrow()
        assertTrue(guitar in store.activeActions())
        val block = TimeMath.blockAt(instant(LocalDate(2026, 12, 15), 19, 0), Sydney, 15, guitar.id)
        store.putBlock(block).getOrThrow()
        val row = summary().categoryRows.single { it.category.id == creative.id }
        assertEquals(0.25, row.totalHours)
    }

    @Test fun CAT_05_archive_hides_from_active_list_not_history() {
        loadFixtureWeek()
        val ps5 = action("Ps5")
        store.archiveAction(ps5.id).getOrThrow()
        assertFalse(store.activeActions().any { it.id == ps5.id })
        assertEquals(2.0, summary().topActions.single { it.action.id == ps5.id }.hours)
    }

    @Test fun CAT_06_delete_only_without_history() {
        loadFixtureWeek()
        assertIs<DataError.HasHistory>(store.deleteAction(action("Ps5").id).exceptionOrNull())
        val unused = store.addAction("Unused", category("Life / Admin").id).getOrThrow()
        assertTrue(store.deleteAction(unused.id).isSuccess)
        assertFalse(store.allActions().any { it.id == unused.id })
    }

    @Test fun CAT_07_names_are_unique_case_insensitive() {
        assertIs<DataError.DuplicateName>(store.addAction("work", category("Life / Admin").id).exceptionOrNull())
        assertIs<DataError.DuplicateName>(store.addCategory(" life / admin ", "#FFFFFF").exceptionOrNull())
        // An archived name can be reused.
        store.archiveAction(action("Ps5").id).getOrThrow()
        assertTrue(store.addAction("Ps5", category("Low-Leverage / Leaks").id).isSuccess)
    }

    @Test fun CAT_08_priority_orders_lists_and_breaks_ties() {
        loadFixtureWeek()
        val health = category("Health & Recovery")
        val output = category("High-Leverage / Output")
        store.updateCategory(health.copy(priority = output.priority)).getOrThrow()
        store.updateCategory(output.copy(priority = health.priority)).getOrThrow()
        val names = summary().topActions.map { it.action.name }
        assertTrue(names.indexOf("Walking/PoGo") < names.indexOf("Work"))
        assertEquals("Health & Recovery", store.allCategories().first().name)
    }

    @Test fun CAT_09_logic_uses_flags_not_names() {
        val sleep = action("Sleep")
        store.updateAction(sleep.copy(name = "Rest")).getOrThrow()
        assertTrue(store.allActions().single { it.id == sleep.id }.isSleep)
        val leaks = category("Low-Leverage / Leaks")
        store.updateCategory(leaks.copy(name = "Drains")).getOrThrow()
        assertTrue(store.allCategories().single { it.id == leaks.id }.isLeak)
    }
}
