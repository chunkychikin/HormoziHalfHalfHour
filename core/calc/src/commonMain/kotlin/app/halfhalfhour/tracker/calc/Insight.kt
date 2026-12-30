package app.halfhalfhour.tracker.calc

/** The one thing worth knowing about a week (DASH-09). The screen turns it into words. */
sealed interface Insight {
    data object NothingLogged : Insight

    /** Leaks take a clearly bigger share than at this point last week. */
    data class LeaksUp(val share: Double, val previousShare: Double, val top: ActionRow?) : Insight

    /** Leaks take a clearly smaller share than at this point last week. */
    data class LeaksDown(val share: Double, val previousShare: Double) : Insight

    /** No clear change, but leaks take a large share. */
    data class LeaksHigh(val share: Double, val top: ActionRow?) : Insight

    /** Leaks are under control: praise the biggest focus. */
    data class HighOutput(val focus: ActionRow) : Insight

    /** Something is logged, but nothing above applies. */
    data object KeepLogging : Insight
}

object Insights {
    /** A change in leak share smaller than this is treated as noise. */
    const val CLEAR_CHANGE: Double = 0.05

    /** From this share of logged time, leaks are the thing to work on. */
    const val HIGH_LEAK_SHARE: Double = 0.10

    /** Shares from less logged time than this swing too much to compare. */
    const val MIN_HOURS_TO_COMPARE: Double = 4.0

    /** [previous] should stop at the same point of its week as [current]; see [Comparison.samePointLastWeek]. */
    fun pick(current: WeekSummary, previous: WeekSummary): Insight {
        if (current.totalHours <= 0.0) return Insight.NothingLogged
        val share = current.leakPctOfLogged
        val before = previous.leakPctOfLogged
        val comparable = current.totalHours >= MIN_HOURS_TO_COMPARE && previous.totalHours >= MIN_HOURS_TO_COMPARE
        return when {
            comparable && share - before >= CLEAR_CHANGE -> Insight.LeaksUp(share, before, current.topLeak)
            comparable && before - share >= CLEAR_CHANGE -> Insight.LeaksDown(share, before)
            share >= HIGH_LEAK_SHARE -> Insight.LeaksHigh(share, current.topLeak)
            else -> current.topFocus?.let { Insight.HighOutput(it) } ?: Insight.KeepLogging
        }
    }
}
