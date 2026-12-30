package app.halfhalfhour.tracker.data

import app.halfhalfhour.tracker.calc.TimeMath
import app.halfhalfhour.tracker.calc.Removal
import app.halfhalfhour.tracker.calc.ActionPicker
import app.halfhalfhour.tracker.calc.EditOptions
import app.halfhalfhour.tracker.testing.Fixtures
import app.halfhalfhour.tracker.testing.Fixtures.instant
import app.halfhalfhour.tracker.testing.ok
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class EditOptionsTest {
    private val store = Fixtures.seededStore(instant(LocalDate(2026, 12, 21), 0, 0))
    private val life = "Life / Admin"
    private val leaks = "Low-Leverage / Leaks"

    private fun action(name: String) = Fixtures.actionNamed(store.allActions(), name)
    private fun category(name: String) = Fixtures.categoryNamed(store.allCategories(), name)
    private fun blocks() = store.blocksBetween(LocalDate(2026, 12, 1), LocalDate(2027, 1, 1))
    private fun content() = EditOptions.content(store.allCategories(), store.allActions(), blocks())
    private fun names(categoryName: String) = content().groups.single { it.category.name == categoryName }.actions.map { it.name }
    private fun pickerNames(categoryName: String) =
        ActionPicker.content(store.allActions(), store.allCategories(), blocks())
            .groups.single { it.category.name == categoryName }.actions.map { it.name }

    @Test fun CAT_11_edit_list_includes_empty_categories_in_order() {
        store.addCategory("Creative", "#E9D5FF").ok()
        val groups = content().groups
        assertEquals(store.allCategories().map { it.id }, groups.map { it.category.id })
        assertEquals("Creative", groups.last().category.name)
        assertTrue(groups.last().actions.isEmpty())
        assertEquals(listOf("Doomscroll", "Ps5", "Gaming", "Idle / Distracted"), names(leaks))
    }

    @Test fun CAT_12_moving_an_action_reorders_edit_list_and_picker() {
        store.moveAction(action("Social").id, 0).ok()
        assertEquals(listOf("Social", "Errands / Commute", "Partner / Family"), names(life).take(3))
        assertEquals(names(life), pickerNames(life))
        store.moveAction(action("Social").id, 1).ok()
        assertEquals(listOf("Errands / Commute", "Social", "Partner / Family"), names(life).take(3))
    }

    @Test fun CAT_12_one_move_goes_straight_to_the_top_or_bottom() {
        val output = "High-Leverage / Output"
        store.moveAction(action("Planning").id, 0).ok()
        assertEquals(listOf("Planning", "Deep Work", "Work"), names(output).take(3))
        store.moveAction(action("Planning").id, Int.MAX_VALUE).ok()
        assertEquals("Planning", names(output).last())
        assertEquals(8, names(output).size)
    }

    @Test fun CAT_12_moving_past_the_ends_changes_nothing() {
        val before = store.allActions()
        store.moveAction(action("Errands / Commute").id, -1).ok()
        store.moveAction(action("Cleaning").id, 99).ok()
        assertEquals(before, store.allActions())
    }

    @Test fun CAT_12_moving_passes_over_archived_actions() {
        store.archiveAction(action("Ps5").id).ok()
        store.moveAction(action("Gaming").id, 0).ok()
        assertEquals(listOf("Gaming", "Doomscroll", "Idle / Distracted"), names(leaks))
        store.moveAction(action("Doomscroll").id, 2).ok()
        assertEquals(listOf("Gaming", "Idle / Distracted", "Doomscroll"), names(leaks))
    }

    @Test fun CAT_13_moving_a_category_reorders_every_list() {
        store.moveCategory(category("Health & Recovery").id, 0).ok()
        assertEquals("Health & Recovery", store.allCategories().first().name)
        assertEquals("Health & Recovery", content().groups.first().category.name)
        assertEquals("Sleep", store.activeActions().first().name)
        val order = store.allCategories()
        store.moveCategory(order.first().id, -1).ok()
        store.moveCategory(order.last().id, order.size).ok()
        assertEquals(order, store.allCategories())
    }

    @Test fun CAT_14_changing_category_puts_the_action_last() {
        store.updateAction(action("Ps5").copy(categoryId = category(life).id)).ok()
        assertEquals("Ps5", names(life).last())
        assertFalse("Ps5" in names(leaks))
    }

    @Test fun CAT_21_only_items_without_history_are_deleted() {
        val ps5 = action("Ps5")
        assertEquals(Removal.Delete, EditOptions.removal(ps5, emptyList()))
        val block = TimeMath.blockAt(Fixtures.instant(Fixtures.WeekStart, 9, 0), Fixtures.Sydney, 15, ps5.id)
        assertEquals(Removal.Archive(0.25), EditOptions.removal(ps5, listOf(block)))
        val category = store.allCategories().first { it.id == ps5.categoryId }
        assertEquals(Removal.Archive(0.25), EditOptions.removal(category, store.allActions(), listOf(block)))
        assertEquals(Removal.Delete, EditOptions.removal(category, emptyList(), listOf(block)))
    }

    @Test fun CAT_20_undoing_an_archive_puts_the_action_back_where_it_was() {
        val before = store.activeActions().map { it.id }
        val ps5 = action("Ps5")
        store.archiveAction(ps5.id).ok()
        store.restoreAction(ps5.id).ok()
        assertEquals(before, store.activeActions().map { it.id })
    }

    @Test fun CAT_15_restore_offers_the_item_again() {
        val ps5 = action("Ps5")
        store.archiveAction(ps5.id).ok()
        assertEquals(listOf(ps5.id), content().archivedActions.map { it.action.id })
        store.restoreAction(ps5.id).ok()
        assertTrue(store.activeActions().any { it.id == ps5.id })

        val leakId = category(leaks).id
        store.archiveCategory(leakId).ok()
        assertFalse(store.activeActions().any { it.categoryId == leakId })
        assertEquals(listOf(leakId), content().archivedCategories.map { it.category.id })
        store.restoreCategory(leakId).ok()
        assertTrue(store.activeActions().any { it.categoryId == leakId })
    }

    @Test fun CAT_15_restore_is_refused_when_the_name_is_taken() {
        val old = action("Ps5")
        store.archiveAction(old.id).ok()
        store.addAction("ps5", category(life).id).ok()
        assertIs<DataError.DuplicateName>(store.restoreAction(old.id).exceptionOrNull())
    }

    @Test fun CAT_16_only_unused_archived_items_can_be_deleted() {
        Fixtures.weekBlocks(store.allActions()).forEach { store.putBlock(it).ok() }
        val typo = store.addAction("Typo", category(life).id).getOrThrow()
        val empty = store.addCategory("Empty", "#E9D5FF").getOrThrow()
        store.archiveAction(action("Ps5").id).ok()
        store.archiveAction(typo.id).ok()
        store.archiveCategory(empty.id).ok()
        store.archiveCategory(category("Education/Upskilling").id).ok()
        val c = content()
        assertEquals(mapOf("Ps5" to false, "Typo" to true), c.archivedActions.associate { it.action.name to it.canDelete })
        assertEquals(mapOf("Empty" to true, "Education/Upskilling" to false), c.archivedCategories.associate { it.category.name to it.canDelete })
        store.deleteAction(typo.id).ok()
        store.deleteCategory(empty.id).ok()
    }
}
