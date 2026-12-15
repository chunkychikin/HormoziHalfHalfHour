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
 * In-memory implementation of every repository. Data is lost when the app closes;
 * SQLDelight replaces this at the end of Phase 2 behind the same interfaces.
 */
class InMemoryTrackerStore(
    private val clock: Clock = Clock.System,
) : CategoryRepository, ActionRepository, BlockRepository, SettingsRepository {

    private val categoryState = MutableStateFlow<List<Category>>(emptyList())
    private val actionState = MutableStateFlow<List<Action>>(emptyList())
    private val blockState = MutableStateFlow<Map<Instant, TimeBlock>>(emptyMap())
    private val settingsState = MutableStateFlow(Settings())
    private var nextId = 1L

    // ---- Categories ----
    override val categories: Flow<List<Category>> = categoryState.asStateFlow()
    override fun allCategories(): List<Category> = categoryState.value.sortedBy { it.priority }

    override fun addCategory(name: String, colorHex: String, description: String?, isLeak: Boolean): Result<Category> = runCatching {
        val clean = cleanName(name)
        if (categoryState.value.any { !it.archived && it.name.equals(clean, ignoreCase = true) }) throw DataError.DuplicateName(clean)
        val priority = (categoryState.value.maxOfOrNull { it.priority } ?: 0) + 1
        Category(CategoryId(nextId++), clean, colorHex, description, isLeak, priority, createdByUser = true)
            .also { c -> categoryState.update { it + c } }
    }

    override fun updateCategory(category: Category): Result<Category> = runCatching {
        val clean = cleanName(category.name)
        if (categoryState.value.none { it.id == category.id }) throw DataError.NotFound("Category")
        if (!category.archived && categoryState.value.any { it.id != category.id && !it.archived && it.name.equals(clean, ignoreCase = true) }) {
            throw DataError.DuplicateName(clean)
        }
        val updated = category.copy(name = clean)
        categoryState.update { list -> list.map { if (it.id == category.id) updated else it } }
        updated
    }

    override fun archiveCategory(id: CategoryId): Result<Unit> = runCatching {
        val c = categoryState.value.firstOrNull { it.id == id } ?: throw DataError.NotFound("Category")
        categoryState.update { list -> list.map { if (it.id == id) c.copy(archived = true) else it } }
    }

    override fun deleteCategory(id: CategoryId): Result<Unit> = runCatching {
        val c = categoryState.value.firstOrNull { it.id == id } ?: throw DataError.NotFound("Category")
        val actionIds = actionState.value.filter { it.categoryId == id }.map { it.id }.toSet()
        if (blockState.value.values.any { it.actionId in actionIds }) throw DataError.HasHistory(c.name)
        if (actionIds.isNotEmpty()) throw DataError.Invalid("Move or delete the actions in \"${c.name}\" first")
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
        val priority = (actionState.value.filter { it.categoryId == categoryId }.maxOfOrNull { it.priority } ?: 0) + 1
        Action(ActionId(nextId++), clean, categoryId, isSleep, priority = priority, createdByUser = true)
            .also { a -> actionState.update { it + a } }
    }

    override fun updateAction(action: Action): Result<Action> = runCatching {
        val clean = cleanName(action.name)
        if (actionState.value.none { it.id == action.id }) throw DataError.NotFound("Action")
        if (categoryState.value.none { it.id == action.categoryId }) throw DataError.NotFound("Category")
        if (!action.archived && actionState.value.any { it.id != action.id && !it.archived && it.name.equals(clean, ignoreCase = true) }) {
            throw DataError.DuplicateName(clean)
        }
        val updated = action.copy(name = clean)
        actionState.update { list -> list.map { if (it.id == action.id) updated else it } }
        updated
    }

    override fun archiveAction(id: ActionId): Result<Unit> = runCatching {
        val a = actionState.value.firstOrNull { it.id == id } ?: throw DataError.NotFound("Action")
        actionState.update { list -> list.map { if (it.id == id) a.copy(archived = true) else it } }
    }

    override fun deleteAction(id: ActionId): Result<Unit> = runCatching {
        val a = actionState.value.firstOrNull { it.id == id } ?: throw DataError.NotFound("Action")
        if (blockState.value.values.any { it.actionId == id }) throw DataError.HasHistory(a.name)
        actionState.update { list -> list.filterNot { it.id == id } }
    }

    // ---- Blocks ----
    override val blocks: Flow<List<TimeBlock>> = blockState.map { it.values.sortedBy { b -> b.startInstant } }

    override fun blocksBetween(from: LocalDate, toExclusive: LocalDate): List<TimeBlock> =
        blockState.value.values.filter { it.localDate >= from && it.localDate < toExclusive }.sortedBy { it.startInstant }

    override fun putBlock(block: TimeBlock): Result<TimeBlock> = runCatching {
        if (block.startInstant > clock.now()) throw DataError.FutureBlock()
        if (actionState.value.none { it.id == block.actionId }) throw DataError.NotFound("Action")
        blockState.update { it + (block.startInstant to block) }
        block
    }

    override fun clearBlock(startInstant: Instant): Result<Unit> = runCatching {
        if (startInstant !in blockState.value) throw DataError.NotFound("Block")
        blockState.update { it - startInstant }
    }

    // ---- Settings ----
    override val settings: Flow<Settings> = settingsState.asStateFlow()
    override fun currentSettings(): Settings = settingsState.value
    override fun updateSettings(settings: Settings) { settingsState.value = settings }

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
        categoryState.value = cats
        actionState.value = acts
        return true
    }

    private fun cleanName(name: String): String {
        val clean = name.trim()
        if (clean.isEmpty()) throw DataError.Invalid("Name cannot be empty")
        return clean
    }
}
