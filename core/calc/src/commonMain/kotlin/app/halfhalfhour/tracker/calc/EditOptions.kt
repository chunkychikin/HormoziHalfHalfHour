package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.TimeBlock

/** An archived item. [canDelete] is false while anything still refers to it. */
data class ArchivedCategory(val category: Category, val canDelete: Boolean)

data class ArchivedAction(val action: Action, val canDelete: Boolean)

/** What the Edit actions screen shows. Unlike the picker, categories without actions are listed. */
data class EditOptionsContent(
    val groups: List<PickerGroup>,
    val archivedCategories: List<ArchivedCategory>,
    /** Archived actions whose category is active. The rest come back into view with their category. */
    val archivedActions: List<ArchivedAction>,
)

/** What removing an item can do. Anything with history is archived, never deleted (CAT-06, CAT-21). */
sealed interface Removal {
    data object Delete : Removal

    /** [hours] is the time logged that must be kept. */
    data class Archive(val hours: Double) : Removal
}

object EditOptions {
    private const val MINUTES_PER_HOUR = 60.0

    fun removal(action: Action, blocks: List<TimeBlock>): Removal {
        val logged = blocks.filter { it.actionId == action.id }
        return if (logged.isEmpty()) Removal.Delete else Removal.Archive(logged.sumOf { it.durationMinutes } / MINUTES_PER_HOUR)
    }

    /** A category can only be deleted once it has no actions, archived ones included. */
    fun removal(category: Category, actions: List<Action>, blocks: List<TimeBlock>): Removal {
        val ids = actions.filter { it.categoryId == category.id }.map { it.id }.toSet()
        return if (ids.isEmpty()) Removal.Delete else Removal.Archive(blocks.filter { it.actionId in ids }.sumOf { it.durationMinutes } / MINUTES_PER_HOUR)
    }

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
