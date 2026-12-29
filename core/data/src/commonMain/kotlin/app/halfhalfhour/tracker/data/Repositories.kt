package app.halfhalfhour.tracker.data

import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.ActionId
import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.CategoryId
import app.halfhalfhour.tracker.model.Settings
import app.halfhalfhour.tracker.model.TimeBlock
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** Which way to move an item in a list the user orders. */
enum class MoveDirection { UP, DOWN }

interface CategoryRepository {
    val categories: Flow<List<Category>>
    fun allCategories(): List<Category>
    fun addCategory(name: String, colorHex: String, description: String? = null, isLeak: Boolean = false): Result<Category>
    fun updateCategory(category: Category): Result<Category>
    fun archiveCategory(id: CategoryId): Result<Unit>
    /** Offers the category for logging again. Refused if an active category took its name. */
    fun restoreCategory(id: CategoryId): Result<Category>
    /** Swaps the category with the active one above ([MoveDirection.UP]) or below it. No change at the ends. */
    fun moveCategory(id: CategoryId, direction: MoveDirection): Result<Unit>
    fun deleteCategory(id: CategoryId): Result<Unit>
}

interface ActionRepository {
    val actions: Flow<List<Action>>
    fun allActions(): List<Action>
    /** Actions offered for logging: not archived, in a category that is not archived. */
    fun activeActions(): List<Action>
    fun addAction(name: String, categoryId: CategoryId, isSleep: Boolean = false): Result<Action>
    /** Saves changes. An action that changes category goes to the end of its new category. */
    fun updateAction(action: Action): Result<Action>
    fun archiveAction(id: ActionId): Result<Unit>
    /** Offers the action for logging again. Refused if an active action took its name. */
    fun restoreAction(id: ActionId): Result<Action>
    /** Swaps the action with the active one above or below it in the same category. No change at the ends. */
    fun moveAction(id: ActionId, direction: MoveDirection): Result<Unit>
    fun deleteAction(id: ActionId): Result<Unit>
}

interface BlockRepository {
    val blocks: Flow<List<TimeBlock>>
    /** Blocks whose local date is in [from, toExclusive). */
    fun blocksBetween(from: LocalDate, toExclusive: LocalDate): List<TimeBlock>
    /** Saves a block, replacing any block that starts at the same instant. */
    fun putBlock(block: TimeBlock): Result<TimeBlock>
    fun clearBlock(startInstant: Instant): Result<Unit>
}

interface SettingsRepository {
    val settings: Flow<Settings>
    fun currentSettings(): Settings
    fun updateSettings(settings: Settings)
}

interface SleepRatingRepository {
    /** Sleep quality 1-5 by wake date. */
    val sleepRatings: Flow<Map<LocalDate, Int>>
    fun currentSleepRatings(): Map<LocalDate, Int>
    /** Sets the rating for a night, or clears it with null. */
    fun rateSleep(wakeDate: LocalDate, quality: Int?): Result<Unit>
}
