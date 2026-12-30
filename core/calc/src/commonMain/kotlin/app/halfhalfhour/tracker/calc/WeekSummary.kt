package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.ActionId
import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.CategoryId
import app.halfhalfhour.tracker.model.TimeBlock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

data class CategoryRow(
    val category: Category,
    val hoursByDay: List<Double>,
    val totalHours: Double,
    val pctOfLogged: Double,
    val pctOfWeek: Double,
)

data class ActionRow(
    val action: Action,
    val category: Category,
    val hours: Double,
    val pctOfLogged: Double,
)

/** Every figure on the weekly dashboard. Formulas: shared/dashboard-maths.md. */
data class WeekSummary(
    val weekStart: LocalDate,
    val filledBlocks: Int,
    val totalHours: Double,
    val weekHours: Double,
    val pctOfWeekLogged: Double,
    val hoursElapsed: Double,
    val unloggedHours: Double,
    val unloggedHoursWholeWeek: Double,
    val categoryRows: List<CategoryRow>,
    val dayTotals: List<Double>,
    val topCategory: Category?,
    val topActions: List<ActionRow>,
) {
    /** Share of the time passed so far that is logged. Same basis as [unloggedHours]. */
    val pctOfElapsedLogged: Double get() = if (hoursElapsed <= 0.0) 0.0 else (totalHours / hoursElapsed).coerceAtMost(1.0)

    val isWeekOver: Boolean get() = hoursElapsed >= weekHours

    /** Time in categories marked as leaks. */
    val leakHours: Double get() = categoryRows.filter { it.category.isLeak }.sumOf { it.totalHours }

    val leakPctOfLogged: Double get() = if (totalHours <= 0.0) 0.0 else leakHours / totalHours

    /** The leak that took the most time, when it is among the top actions. */
    val topLeak: ActionRow? get() = topActions.firstOrNull { it.category.isLeak }

    /** The most time spent on something that is neither a leak nor sleep. */
    val topFocus: ActionRow? get() = topActions.firstOrNull { !it.category.isLeak && !it.action.isSleep }

    val topAction: Action? get() = topActions.firstOrNull()?.action
}

object WeekSummaryCalculator {
    const val TOP_ACTIONS_LIMIT: Int = 10
    private const val MINUTES_PER_HOUR = 60.0

    fun summarize(
        weekStart: LocalDate,
        blocks: List<TimeBlock>,
        categories: List<Category>,
        actions: List<Action>,
        now: Instant,
        tz: TimeZone,
    ): WeekSummary {
        val actionById = actions.associateBy { it.id }
        val categoryById = categories.associateBy { it.id }
        val days = TimeMath.DAYS_PER_WEEK

        val minutesByCategoryDay = mutableMapOf<CategoryId, IntArray>()
        val minutesByAction = mutableMapOf<ActionId, Int>()
        var filled = 0
        var totalMinutes = 0
        for (block in blocks) {
            val day = TimeMath.dayIndex(weekStart, block.localDate) ?: continue
            val action = actionById[block.actionId] ?: continue
            if (action.categoryId !in categoryById) continue
            filled++
            totalMinutes += block.durationMinutes
            minutesByCategoryDay.getOrPut(action.categoryId) { IntArray(days) }[day] += block.durationMinutes
            minutesByAction[action.id] = (minutesByAction[action.id] ?: 0) + block.durationMinutes
        }

        val weekHours = TimeMath.weekHours(weekStart, tz)
        val totalHours = totalMinutes / MINUTES_PER_HOUR
        val elapsed = TimeMath.hoursElapsed(weekStart, now, tz)
        fun pctOfLogged(hours: Double) = if (totalMinutes == 0) 0.0 else hours / totalHours

        val rows = categories
            .filter { !it.archived || it.id in minutesByCategoryDay }
            .sortedBy { it.priority }
            .map { c ->
                val perDay = minutesByCategoryDay[c.id] ?: IntArray(days)
                val total = perDay.sum() / MINUTES_PER_HOUR
                CategoryRow(c, perDay.map { it / MINUTES_PER_HOUR }, total, pctOfLogged(total), total / weekHours)
            }

        val dayTotals = (0 until days).map { d -> minutesByCategoryDay.values.sumOf { it[d] } / MINUTES_PER_HOUR }

        val topCategory = rows
            .filter { it.totalHours > 0 }
            .sortedWith(compareByDescending<CategoryRow> { it.totalHours }.thenBy { it.category.priority })
            .firstOrNull()?.category

        val topActions = minutesByAction
            .filterValues { it > 0 }
            .map { (id, minutes) ->
                val action = actionById.getValue(id)
                val category = categoryById.getValue(action.categoryId)
                ActionRow(action, category, minutes / MINUTES_PER_HOUR, pctOfLogged(minutes / MINUTES_PER_HOUR))
            }
            .sortedWith(
                compareByDescending<ActionRow> { it.hours }
                    .thenBy { it.category.priority }
                    .thenBy { it.action.priority },
            )
            .take(TOP_ACTIONS_LIMIT)

        return WeekSummary(
            weekStart = weekStart,
            filledBlocks = filled,
            totalHours = totalHours,
            weekHours = weekHours,
            pctOfWeekLogged = totalHours / weekHours,
            hoursElapsed = elapsed,
            unloggedHours = (elapsed - totalHours).coerceAtLeast(0.0),
            unloggedHoursWholeWeek = weekHours - totalHours,
            categoryRows = rows,
            dayTotals = dayTotals,
            topCategory = topCategory,
            topActions = topActions,
        )
    }
}
