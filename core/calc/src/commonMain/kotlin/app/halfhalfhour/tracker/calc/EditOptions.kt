package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.TimeBlock

/** An archived item. [canDelete] is false while anything still refers to it. */
data class ArchivedCategory(val category: Category, val canDelete: Boolean)

data class ArchivedAction(val action: Action, val canDelete: Boolean)

/** What the Edit options screen shows. Unlike the picker, categories without actions are listed. */
data class EditOptionsContent(
    val groups: List<PickerGroup>,
    val archivedCategories: List<ArchivedCategory>,
    /** Archived actions whose category is active. The rest come back into view with their category. */
    val archivedActions: List<ArchivedAction>,
)

object EditOptions {
    fun content(categories: List<Category>, actions: List<Action>, blocks: List<TimeBlock>): EditOptionsContent {
        val (archived, active) = categories.sortedBy { it.priority }.partition { it.archived }
        val ordered = actions.sortedBy { it.priority }
        val loggedIds = blocks.map { it.actionId }.toSet()
        return EditOptionsContent(
            groups = active.map { c -> PickerGroup(c, ordered.filter { it.categoryId == c.id && !it.archived }) },
            archivedCategories = archived.map { c -> ArchivedCategory(c, canDelete = actions.none { it.categoryId == c.id }) },
            archivedActions = active.flatMap { c ->
                ordered.filter { it.categoryId == c.id && it.archived }.map { ArchivedAction(it, canDelete = it.id !in loggedIds) }
            },
        )
    }
}
