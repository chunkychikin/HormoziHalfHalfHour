package app.halfhalfhour.tracker.model

/**
 * A user-defined group of actions. Behaviour hangs off [isLeak], never [name].
 * [priority] orders categories everywhere and breaks ranking ties (lower first).
 */
data class Category(
    val id: CategoryId,
    val name: String,
    val colorHex: String,
    val description: String? = null,
    val isLeak: Boolean = false,
    val priority: Int,
    val archived: Boolean = false,
    val createdByUser: Boolean = false,
)
