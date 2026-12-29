package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.ActionId
import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.TimeBlock

data class PickerGroup(val category: Category, val actions: List<Action>)

/** What the action picker shows. With a search query only [results] is filled. */
data class PickerContent(
    val favourites: List<Action>,
    val recent: List<Action>,
    val groups: List<PickerGroup>,
    val results: List<Action>,
)

object ActionPicker {
    const val DEFAULT_RECENT_LIMIT: Int = 5

    /** Distinct actions from the most recent blocks, newest first. */
    fun recentActionIds(blocks: List<TimeBlock>, limit: Int = DEFAULT_RECENT_LIMIT): List<ActionId> =
        blocks.sortedByDescending { it.startInstant }.map { it.actionId }.distinct().take(limit)

    /**
     * Favourites first, then recent (without favourites), then every category by priority.
     * [repeat] is left out of recent because the sheet already offers it as the repeat button.
     * Archived actions and actions in archived categories are never offered.
     */
    fun content(
        actions: List<Action>,
        categories: List<Category>,
        blocks: List<TimeBlock>,
        query: String = "",
        recentLimit: Int = DEFAULT_RECENT_LIMIT,
        repeat: ActionId? = null,
    ): PickerContent {
        val activeCategories = categories.filterNot { it.archived }.sortedBy { it.priority }
        val categoryById = activeCategories.associateBy { it.id }
        val offered = actions
            .filter { !it.archived && it.categoryId in categoryById }
            .sortedWith(compareBy({ categoryById.getValue(it.categoryId).priority }, { it.priority }))
        val q = query.trim()
        if (q.isNotEmpty()) {
            return PickerContent(emptyList(), emptyList(), emptyList(), offered.filter { it.name.contains(q, ignoreCase = true) })
        }
        val offeredById = offered.associateBy { it.id }
        val favourites = offered.filter { it.isFavourite }
        val favouriteIds = favourites.map { it.id }.toSet()
        val recent = recentActionIds(blocks, blocks.size)
            .filter { it !in favouriteIds && it != repeat }
            .mapNotNull { offeredById[it] }
            .take(recentLimit)
        val groups = activeCategories.mapNotNull { c ->
            offered.filter { it.categoryId == c.id }.takeIf { it.isNotEmpty() }?.let { PickerGroup(c, it) }
        }
        return PickerContent(favourites, recent, groups, emptyList())
    }
}
