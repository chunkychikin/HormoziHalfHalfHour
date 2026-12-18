package app.halfhalfhour.tracker.data

import app.halfhalfhour.tracker.model.ActionId
import app.halfhalfhour.tracker.model.TimeBlock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * The logging actions the screens call: log one or many slots, or clear them. Each slot
 * becomes one block of the current slot length; logging over a block replaces it.
 */
class BlockLogger(
    private val store: TrackerStore,
    private val tz: () -> TimeZone,
) {
    /** Logs [actionId] into every slot starting at [slotStarts]. Returns how many were saved. */
    fun log(slotStarts: List<Instant>, actionId: ActionId): Result<Int> = runCatching {
        val minutes = store.currentSettings().slotMinutes
        val zone = tz()
        store.batch {
            slotStarts.distinct().forEach { start ->
                val local = start.toLocalDateTime(zone)
                val _ = store.putBlock(TimeBlock(local.date, local.hour * 60 + local.minute, minutes, start, actionId)).getOrThrow()
            }
        }
        slotStarts.distinct().size
    }

    /** Clears the blocks starting at [slotStarts]; empty slots are skipped. Returns how many were cleared. */
    fun clear(slotStarts: List<Instant>): Result<Int> = runCatching {
        val logged = slotStarts.distinct().filter { store.hasBlockAt(it) }
        store.batch { logged.forEach { store.clearBlock(it).getOrThrow() } }
        logged.size
    }
}
