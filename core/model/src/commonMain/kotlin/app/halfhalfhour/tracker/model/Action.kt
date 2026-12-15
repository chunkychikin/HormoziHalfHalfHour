package app.halfhalfhour.tracker.model

/**
 * Something you log into a block. Sleep stats read blocks whose action has [isSleep].
 * [priority] orders actions within their category (lower first).
 */
data class Action(
    val id: ActionId,
    val name: String,
    val categoryId: CategoryId,
    val isSleep: Boolean = false,
    val isFavourite: Boolean = false,
    val priority: Int,
    val archived: Boolean = false,
    val createdByUser: Boolean = false,
)
