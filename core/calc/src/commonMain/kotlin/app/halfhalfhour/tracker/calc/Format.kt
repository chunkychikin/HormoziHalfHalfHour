package app.halfhalfhour.tracker.calc

import kotlin.math.abs
import kotlin.math.roundToLong

/** Text for numbers on the dashboard. "-" means there is nothing to show. */
object Format {
    const val NONE: String = "-"
    private const val MINUS = "−"
    private const val ROUNDING_NUDGE = 1e-6

    /** Hours to at most two decimals, trailing zeros dropped: 30.5 h, 21.75 h, 0 h. */
    fun hours(h: Double): String = "${decimals(h, 2)} h"

    /** A share (0.181547) as a percentage to one decimal: 18.2%. */
    fun percent(share: Double): String = "${decimals(share * 100, 1)}%"

    fun signedHours(h: Double): String = signed(h, 2) + " h"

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
