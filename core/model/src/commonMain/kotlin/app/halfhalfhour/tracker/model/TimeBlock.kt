package app.halfhalfhour.tracker.model

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * One logged block. It stores its own wall-clock start and duration, so a later
 * slot-length change never rewrites history. [startInstant] is unique and tells
 * apart the repeated hour on a daylight-saving end day.
 */
data class TimeBlock(
    val localDate: LocalDate,
    val startMinute: Int,
    val durationMinutes: Int,
    val startInstant: Instant,
    val actionId: ActionId,
    val note: String? = null,
) {
    init {
        require(startMinute in 0 until MINUTES_PER_CALENDAR_DAY) { "startMinute out of range: $startMinute" }
        require(durationMinutes > 0) { "durationMinutes must be positive" }
    }

    companion object {
        /** Wall-clock minutes in a calendar day; used only to validate startMinute. */
        const val MINUTES_PER_CALENDAR_DAY: Int = 24 * 60
    }
}
