package app.halfhalfhour.tracker.ui

import app.halfhalfhour.tracker.data.BlockLogger
import app.halfhalfhour.tracker.data.TrackerStore
import app.halfhalfhour.tracker.model.Action
import kotlin.time.Instant

/** The changes the screens can make. Each returns an error message to show, or null. */
class LogController(private val store: TrackerStore, private val logger: BlockLogger) {
    fun log(slotStarts: List<Instant>, action: Action): String? =
        logger.log(slotStarts, action.id).exceptionOrNull()?.message

    fun clear(slotStarts: List<Instant>): String? =
        logger.clear(slotStarts).exceptionOrNull()?.message

    fun toggleFavourite(action: Action): String? =
        store.updateAction(action.copy(isFavourite = !action.isFavourite)).exceptionOrNull()?.message
}
