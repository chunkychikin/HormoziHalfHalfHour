package app.halfhalfhour.tracker.ui

import app.halfhalfhour.tracker.data.MoveDirection
import app.halfhalfhour.tracker.data.TrackerStore
import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.CategoryId

/** The changes the Edit options screen can make. Each returns an error message to show, or null. */
class OptionsController(private val store: TrackerStore) {
    fun addAction(name: String, categoryId: CategoryId, isSleep: Boolean): String? = store.addAction(name, categoryId, isSleep).error()
    fun saveAction(action: Action): String? = store.updateAction(action).error()
    fun moveAction(action: Action, direction: MoveDirection): String? = store.moveAction(action.id, direction).error()
    fun archiveAction(action: Action): String? = store.archiveAction(action.id).error()
    fun restoreAction(action: Action): String? = store.restoreAction(action.id).error()
    fun deleteAction(action: Action): String? = store.deleteAction(action.id).error()

    fun addCategory(name: String, colorHex: String, isLeak: Boolean): String? = store.addCategory(name, colorHex, isLeak = isLeak).error()
    fun saveCategory(category: Category): String? = store.updateCategory(category).error()
    fun moveCategory(category: Category, direction: MoveDirection): String? = store.moveCategory(category.id, direction).error()
    fun archiveCategory(category: Category): String? = store.archiveCategory(category.id).error()
    fun restoreCategory(category: Category): String? = store.restoreCategory(category.id).error()
    fun deleteCategory(category: Category): String? = store.deleteCategory(category.id).error()

    private fun Result<*>.error(): String? = exceptionOrNull()?.let { it.message ?: "Could not save the change" }
}
