package app.halfhalfhour.tracker.model

import kotlinx.datetime.LocalTime

/** User settings. Defaults follow shared/product-spec.md. */
data class Settings(
    val slotMinutes: Int = DEFAULT_SLOT_MINUTES,
    val reminderGapHours: Int = 4,
    val sleepWindowStart: LocalTime = LocalTime(23, 0),
    val sleepWindowEnd: LocalTime = LocalTime(7, 0),
) {
    init {
        require(slotMinutes > 0 && (24 * 60) % slotMinutes == 0) { "slotMinutes must divide a day: $slotMinutes" }
    }

    companion object {
        const val DEFAULT_SLOT_MINUTES: Int = 15
    }
}
