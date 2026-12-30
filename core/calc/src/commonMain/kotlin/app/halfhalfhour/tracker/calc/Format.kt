package app.halfhalfhour.tracker.calc

import kotlin.math.abs
import kotlin.math.roundToLong

/** Text for numbers on the dashboard. "-" means there is nothing to show. */
object Format {
    const val NONE: String = "-"
    private const val MINUS = "−"
    private const val ROUNDING_NUDGE = 1e-6
    private const val MINUTES_PER_HOUR = 60

    /** Hours and minutes, to the nearest minute: 30 h 30 min, 14 h, 45 min, 0 min. */
    fun hours(h: Double): String {
        val total = (abs(h) * MINUTES_PER_HOUR + ROUNDING_NUDGE).roundToLong()
        val whole = total / MINUTES_PER_HOUR
        val rest = total % MINUTES_PER_HOUR
        return when {
            whole == 0L -> "$rest min"
            rest == 0L -> "$whole h"
            else -> "$whole h $rest min"
        }
    }

    /** Hours and minutes where space is tight, such as chart labels: 21:45, 0:15. */
    fun clock(h: Double): String {
        val total = (h * MINUTES_PER_HOUR + ROUNDING_NUDGE).roundToLong()
        return "${total / MINUTES_PER_HOUR}:${(total % MINUTES_PER_HOUR).toString().padStart(2, '0')}"
    }

    /** A share (0.181547) as a percentage to one decimal: 18.2%. */
    fun percent(share: Double): String = "${decimals(share * 100, 1)}%"

    /** A change in hours and minutes with a sign: +1 h 30 min, −45 min, no change. */
    fun signedHours(h: Double): String {
        val text = hours(h)
        return when {
            text == "0 min" -> "no change"
            h > 0 -> "+$text"
            else -> "$MINUS$text"
        }
    }

    /** Percentage points to one decimal with a sign: +1.4 pp, −13.3 pp, 0 pp. */
    fun signedPoints(pp: Double): String = signed(pp, 1) + " pp"

    /** Whole minutes, or [NONE] when null: "37 min". */
    fun minutes(m: Double?): String = m?.let { "${it.roundToLong()} min" } ?: NONE

    private fun signed(v: Double, places: Int): String {
        val text = decimals(abs(v), places)
        return when {
            text == "0" -> "0"
            v > 0 -> "+$text"
            else -> "$MINUS$text"
        }
    }

    /** Rounds half away from zero to [places] decimals and drops trailing zeros. */
    fun decimals(v: Double, places: Int): String {
        var scale = 1L
        repeat(places) { scale *= 10 }
        // The nudge stops binary fractions like 13.249999… from rounding down.
        val scaled = (abs(v) * scale + ROUNDING_NUDGE).roundToLong()
        val whole = scaled / scale
        val frac = (scaled % scale).toString().padStart(places, '0').trimEnd('0')
        val sign = if (v < 0 && scaled != 0L) "-" else ""
        return if (frac.isEmpty()) "$sign$whole" else "$sign$whole.$frac"
    }
}
