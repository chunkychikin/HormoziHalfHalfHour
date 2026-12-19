package app.halfhalfhour.tracker.data

import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.ActionId
import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.CategoryId
import app.halfhalfhour.tracker.model.Settings
import app.halfhalfhour.tracker.model.TimeBlock
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** Everything the store holds, as read back from storage. */
data class TrackerSnapshot(
    val categories: List<Category>,
    val actions: List<Action>,
    val blocks: List<TimeBlock>,
    val settings: Settings,
    /** Sleep quality 1-5 by wake date; unrated nights are absent. */
    val sleepRatings: Map<LocalDate, Int> = emptyMap(),
)

/**
 * Where [TrackerStore] writes through to. The store keeps the working copy in memory and checks
 * every rule; persistence only saves and loads rows.
 */
interface TrackerPersistence {
    fun load(): TrackerSnapshot
    fun saveCategory(category: Category)
    fun deleteCategory(id: CategoryId)
    fun saveAction(action: Action)
    fun deleteAction(id: ActionId)
    fun saveBlock(block: TimeBlock, updatedAt: Instant)
    fun deleteBlock(startInstant: Instant)
    fun saveSettings(settings: Settings)
    /** Saves a rating, or removes it when [quality] is null. */
    fun saveSleepRating(wakeDate: LocalDate, quality: Int?)
    /** Runs [body] as one unit, so a seed or a range fill is saved whole or not at all. */
    fun transaction(body: () -> Unit) = body()
}

/** Keeps nothing: data lives only as long as the store. Used by tests and previews. */
object NoPersistence : TrackerPersistence {
    override fun load() = TrackerSnapshot(emptyList(), emptyList(), emptyList(), Settings())
    override fun saveCategory(category: Category) = Unit
    override fun deleteCategory(id: CategoryId) = Unit
    override fun saveAction(action: Action) = Unit
    override fun deleteAction(id: ActionId) = Unit
    override fun saveBlock(block: TimeBlock, updatedAt: Instant) = Unit
    override fun deleteBlock(startInstant: Instant) = Unit
    override fun saveSettings(settings: Settings) = Unit
    override fun saveSleepRating(wakeDate: LocalDate, quality: Int?) = Unit
}
