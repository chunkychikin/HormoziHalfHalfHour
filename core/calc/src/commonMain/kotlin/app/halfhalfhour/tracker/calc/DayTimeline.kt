package app.halfhalfhour.tracker.calc

import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.TimeBlock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** One row of the day view: a slot and whatever is logged in it. */
data class TimelineRow(
    val slot: Slot,
    val block: TimeBlock?,
    val action: Action?,
    val category: Category?,
    val isCurrent: Boolean,
    val isFuture: Boolean,
    /** True when this row starts a run of the same action, so its label is shown. */
    val isRunStart: Boolean,
)

object DayTimeline {
    /** Rows for every slot on [date]. A block covers every slot that starts inside it. */
    fun build(
        date: LocalDate,
        tz: TimeZone,
        slotMinutes: Int,
        blocks: List<TimeBlock>,
        actions: List<Action>,
        categories: List<Category>,
        now: Instant,
    ): List<TimelineRow> {
        val actionById = actions.associateBy { it.id }
        val categoryById = categories.associateBy { it.id }
        val sorted = blocks.sortedBy { it.startInstant }
        val slots = TimeMath.slotsFor(date, tz, slotMinutes)
        val current = slots.lastOrNull { it.startInstant <= now }?.takeIf { now < it.startInstant + slotMinutes.minutes }
        var previousActionId: Any? = null
        return slots.map { slot ->
            val block = sorted.lastOrNull {
                it.startInstant <= slot.startInstant && slot.startInstant < it.startInstant + it.durationMinutes.minutes
            }
            val action = block?.let { actionById[it.actionId] }
            val row = TimelineRow(
                slot = slot,
                block = block,
                action = action,
                category = action?.let { categoryById[it.categoryId] },
                isCurrent = slot == current,
                isFuture = slot.startInstant > now,
                isRunStart = action != null && action.id != previousActionId,
            )
            previousActionId = action?.id
            row
        }
    }

    /**
     * Index to scroll to so the current slot shows with [leadRows] rows of context above it;
     * the first slot when [now] is not on this day.
     */
    fun scrollTarget(rows: List<TimelineRow>, leadRows: Int = 0): Int =
        (rows.indexOfFirst { it.isCurrent } - leadRows).coerceAtLeast(0)

    /** The action of the latest block that starts before [instant] (for "same as previous" at the top of a day). */
    fun lastActionBefore(blocks: List<TimeBlock>, instant: Instant, actions: List<Action>): Action? {
        val id = blocks.filter { it.startInstant < instant }.maxByOrNull { it.startInstant }?.actionId ?: return null
        return actions.firstOrNull { it.id == id }
    }

    /**
     * The action to use for "same as previous" on the row at [index]: the nearest logged
     * row before it, or [fallback] (for example the last block of the day before).
     */
    fun previousAction(rows: List<TimelineRow>, index: Int, fallback: Action? = null): Action? =
        rows.take(index).lastOrNull { it.action != null }?.action ?: fallback

    /** Rows between two indexes in either order, inclusive, skipping future slots. */
    fun range(rows: List<TimelineRow>, a: Int, b: Int): List<TimelineRow> =
        rows.subList(minOf(a, b), maxOf(a, b) + 1).filterNot { it.isFuture }
}
