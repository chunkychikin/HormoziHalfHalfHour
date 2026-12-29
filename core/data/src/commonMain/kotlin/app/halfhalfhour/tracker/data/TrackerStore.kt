package app.halfhalfhour.tracker.data

import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.ActionId
import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.CategoryId
import app.halfhalfhour.tracker.model.Settings
import app.halfhalfhour.tracker.model.TimeBlock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Implements every repository. Holds a working copy in memory, checks every rule, and writes
 * each change through to [persistence] (SQLDelight in the app, [NoPersistence] in tests).
 */
class TrackerStore(
    private val clock: Clock = Clock.System,
    private val persistence: TrackerPersistence = NoPersistence,
) : CategoryRepository, ActionRepository, BlockRepository, SettingsRepository, SleepRatingRepository {

    private val snapshot = persistence.load()
    private val categoryState = MutableStateFlow(snapshot.categories)
    private val actionState = MutableStateFlow(snapshot.actions)
    private val blockState = MutableStateFlow(snapshot.blocks.associateBy { it.startInstant })
    private val settingsState = MutableStateFlow(snapshot.settings)
    private val ratingState = MutableStateFlow(snapshot.sleepRatings)
    private var nextId = maxOf(
        snapshot.categories.maxOfOrNull { it.id.value } ?: 0L,
        snapshot.actions.maxOfOrNull { it.id.value } ?: 0L,
    ) + 1

    // ---- Categories ----
    override val categories: Flow<List<Category>> = categoryState.asStateFlow()
    override fun allCategories(): List<Category> = categoryState.value.sortedBy { it.priority }

    override fun addCategory(name: String, colorHex: String, description: String?, isLeak: Boolean): Result<Category> = runCatching {
        val clean = cleanName(name)
        if (categoryState.value.any { !it.archived && it.name.equals(clean, ignoreCase = true) }) throw DataError.DuplicateName(clean)
        val priority = (categoryState.value.maxOfOrNull { it.priority } ?: 0) + 1
        Category(CategoryId(nextId++), clean, colorHex, description, isLeak, priority, createdByUser = true)
            .also { c -> persistence.saveCategory(c); categoryState.update { it + c } }
    }

    override fun updateCategory(category: Category): Result<Category> = runCatching {
        val clean = cleanName(category.name)
        if (categoryState.value.none { it.id == category.id }) throw DataError.NotFound("Category")
        if (!category.archived && categoryState.value.any { it.id != category.id && !it.archived && it.name.equals(clean, ignoreCase = true) }) {
            throw DataError.DuplicateName(clean)
        }
        val updated = category.copy(name = clean)
        persistence.saveCategory(updated)
        categoryState.update { list -> list.map { if (it.id == category.id) updated else it } }
        updated
    }

    override fun archiveCategory(id: CategoryId): Result<Unit> = runCatching {
        val c = categoryState.value.firstOrNull { it.id == id } ?: throw DataError.NotFound("Category")
        val archived = c.copy(archived = true)
        persistence.saveCategory(archived)
        categoryState.update { list -> list.map { if (it.id == id) archived else it } }
    }

    override fun restoreCategory(id: CategoryId): Result<Category> = runCatching {
        val c = categoryState.value.firstOrNull { it.id == id } ?: throw DataError.NotFound("Category")
        updateCategory(c.copy(archived = false)).getOrThrow()
    }

    override fun moveCategory(id: CategoryId, toIndex: Int): Result<Unit> = runCatching {
        if (categoryState.value.none { it.id == id }) throw DataError.NotFound("Category")
        val changed = moved(allCategories(), toIndex, { it.id == id }, { it.archived })
            .mapIndexed { i, c -> c.copy(priority = i + 1) }
            .filter { it !in categoryState.value }
            .associateBy { it.id }
        if (changed.isEmpty()) return@runCatching
        persistence.transaction { changed.values.forEach(persistence::saveCategory) }
        categoryState.update { list -> list.map { changed[it.id] ?: it } }
    }

    override fun deleteCategory(id: CategoryId): Result<Unit> = runCatching {
        val c = categoryState.value.firstOrNull { it.id == id } ?: throw DataError.NotFound("Category")
        val actionIds = actionState.value.filter { it.categoryId == id }.map { it.id }.toSet()
        if (blockState.value.values.any { it.actionId in actionIds }) throw DataError.HasHistory(c.name)
        if (actionIds.isNotEmpty()) throw DataError.Invalid("Move or delete the actions in \"${c.name}\" first")
        persistence.deleteCategory(id)
        categoryState.update { list -> list.filterNot { it.id == id } }
    }

    // ---- Actions ----
    override val actions: Flow<List<Action>> = actionState.asStateFlow()
    override fun allActions(): List<Action> = actionState.value.sortedBy { it.priority }

    override fun activeActions(): List<Action> {
        val activeCategories = categoryState.value.filterNot { it.archived }.associateBy { it.id }
        return actionState.value
            .filter { !it.archived && it.categoryId in activeCategories }
            .sortedWith(compareBy({ activeCategories.getValue(it.categoryId).priority }, { it.priority }))
    }

    override fun addAction(name: String, categoryId: CategoryId, isSleep: Boolean): Result<Action> = runCatching {
        val clean = cleanName(name)
        if (categoryState.value.none { it.id == categoryId }) throw DataError.NotFound("Category")
        if (actionState.value.any { !it.archived && it.name.equals(clean, ignoreCase = true) }) throw DataError.DuplicateName(clean)
        Action(ActionId(nextId++), clean, categoryId, isSleep, priority = nextActionPriority(categoryId), createdByUser = true)
            .also { a -> persistence.saveAction(a); actionState.update { it + a } }
    }

    override fun updateAction(action: Action): Result<Action> = runCatching {
        val clean = cleanName(action.name)
        val current = actionState.value.firstOrNull { it.id == action.id } ?: throw DataError.NotFound("Action")
        if (categoryState.value.none { it.id == action.categoryId }) throw DataError.NotFound("Category")
        if (!action.archived && actionState.value.any { it.id != action.id && !it.archived && it.name.equals(clean, ignoreCase = true) }) {
            throw DataError.DuplicateName(clean)
        }
        val priority = if (action.categoryId == current.categoryId) action.priority else nextActionPriority(action.categoryId)
        val updated = action.copy(name = clean, priority = priority)
        persistence.saveAction(updated)
        actionState.update { list -> list.map { if (it.id == action.id) updated else it } }
        updated
    }

    override fun archiveAction(id: ActionId): Result<Unit> = runCatching {
        val a = actionState.value.firstOrNull { it.id == id } ?: throw DataError.NotFound("Action")
        val archived = a.copy(archived = true)
        persistence.saveAction(archived)
        actionState.update { list -> list.map { if (it.id == id) archived else it } }
    }

    override fun restoreAction(id: ActionId): Result<Action> = runCatching {
        val a = actionState.value.firstOrNull { it.id == id } ?: throw DataError.NotFound("Action")
        updateAction(a.copy(archived = false)).getOrThrow()
    }

    override fun moveAction(id: ActionId, toIndex: Int): Result<Unit> = runCatching {
        val a = actionState.value.firstOrNull { it.id == id } ?: throw DataError.NotFound("Action")
        val siblings = allActions().filter { it.categoryId == a.categoryId }
        val changed = moved(siblings, toIndex, { it.id == id }, { it.archived })
            .mapIndexed { i, s -> s.copy(priority = i + 1) }
            .filter { it !in siblings }
            .associateBy { it.id }
        if (changed.isEmpty()) return@runCatching
        persistence.transaction { changed.values.forEach(persistence::saveAction) }
        actionState.update { list -> list.map { changed[it.id] ?: it } }
    }

    private fun nextActionPriority(categoryId: CategoryId): Int =
        (actionState.value.filter { it.categoryId == categoryId }.maxOfOrNull { it.priority } ?: 0) + 1

    override fun deleteAction(id: ActionId): Result<Unit> = runCatching {
        val a = actionState.value.firstOrNull { it.id == id } ?: throw DataError.NotFound("Action")
        if (blockState.value.values.any { it.actionId == id }) throw DataError.HasHistory(a.name)
        persistence.deleteAction(id)
        actionState.update { list -> list.filterNot { it.id == id } }
    }

    // ---- Blocks ----
    override val blocks: Flow<List<TimeBlock>> = blockState.map { it.values.sortedBy { b -> b.startInstant } }

    override fun blocksBetween(from: LocalDate, toExclusive: LocalDate): List<TimeBlock> =
        blockState.value.values.filter { it.localDate >= from && it.localDate < toExclusive }.sortedBy { it.startInstant }

    override fun putBlock(block: TimeBlock): Result<TimeBlock> = runCatching {
        if (block.startInstant > clock.now()) throw DataError.FutureBlock()
        if (actionState.value.none { it.id == block.actionId }) throw DataError.NotFound("Action")
        persistence.saveBlock(block, clock.now())
        blockState.update { it + (block.startInstant to block) }
        block
    }

    fun hasBlockAt(startInstant: Instant): Boolean = startInstant in blockState.value

    override fun clearBlock(startInstant: Instant): Result<Unit> = runCatching {
        if (startInstant !in blockState.value) throw DataError.NotFound("Block")
        persistence.deleteBlock(startInstant)
        blockState.update { it - startInstant }
    }

    // ---- Settings ----
    override val settings: Flow<Settings> = settingsState.asStateFlow()
    override fun currentSettings(): Settings = settingsState.value
    override fun updateSettings(settings: Settings) {
        persistence.saveSettings(settings)
        settingsState.value = settings
    }

    // ---- Sleep ratings ----
    override val sleepRatings: Flow<Map<LocalDate, Int>> = ratingState.asStateFlow()
    override fun currentSleepRatings(): Map<LocalDate, Int> = ratingState.value

    override fun rateSleep(wakeDate: LocalDate, quality: Int?): Result<Unit> = runCatching {
        if (quality != null && quality !in SLEEP_QUALITY) throw DataError.Invalid("Rating must be ${SLEEP_QUALITY.first}-${SLEEP_QUALITY.last}")
        persistence.saveSleepRating(wakeDate, quality)
        ratingState.update { if (quality == null) it - wakeDate else it + (wakeDate to quality) }
    }

    /** Runs several changes as one save, e.g. a range fill. Memory is updated as each change succeeds. */
    fun <T> batch(body: () -> T): T {
        var result: T? = null
        persistence.transaction { result = body() }
        @Suppress("UNCHECKED_CAST")
        return result as T
    }

    // ---- Seeding ----
    /** Loads [seed] only when the store has no categories yet. Returns true if it seeded. */
    fun seedIfEmpty(seed: SeedData = SeedData.Default): Boolean {
        if (categoryState.value.isNotEmpty()) return false
        val cats = mutableListOf<Category>()
        val acts = mutableListOf<Action>()
        seed.categories.forEachIndexed { ci, sc ->
            val cat = Category(CategoryId(nextId++), sc.name, sc.colorHex, sc.description, sc.isLeak, priority = ci + 1)
            cats += cat
            sc.actions.forEachIndexed { ai, sa ->
                acts += Action(ActionId(nextId++), sa.name, cat.id, isSleep = sa.isSleep, priority = ai + 1)
            }
        }
        persistence.transaction {
            cats.forEach(persistence::saveCategory)
            acts.forEach(persistence::saveAction)
        }
        categoryState.value = cats
        actionState.value = acts
        return true
    }

    companion object {
        val SLEEP_QUALITY: IntRange = 1..5
    }

    /** [items] with the target at [toIndex] among the visible ones; hidden (archived) items keep their neighbours. */
    private fun <T> moved(items: List<T>, toIndex: Int, isTarget: (T) -> Boolean, isHidden: (T) -> Boolean): List<T> {
        val target = items.first(isTarget)
        val visible = items.filterNot(isHidden)
        val to = toIndex.coerceIn(0, visible.lastIndex.coerceAtLeast(0))
        if (visible.indexOf(target) == to) return items
        val rest = items - target
        val restVisible = visible - target
        val at = restVisible.getOrNull(to)?.let(rest::indexOf) ?: (rest.indexOf(restVisible.last()) + 1)
        return rest.take(at) + target + rest.drop(at)
    }

    private fun cleanName(name: String): String {
        val clean = name.trim()
        if (clean.isEmpty()) throw DataError.Invalid("Name cannot be empty")
        return clean
    }
}
