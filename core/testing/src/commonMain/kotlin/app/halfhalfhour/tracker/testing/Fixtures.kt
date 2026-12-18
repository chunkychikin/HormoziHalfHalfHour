package app.halfhalfhour.tracker.testing

import app.halfhalfhour.tracker.data.TrackerStore
import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.TimeBlock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Shared test setup: Sydney time, seeded data, and the real sheet week from specs/fixtures. */
object Fixtures {
    val Sydney: TimeZone = TimeZone.of("Australia/Sydney")
    val WeekStart: LocalDate = LocalDate(2026, 12, 14)
    const val SLOT_MINUTES: Int = 15

    fun instant(date: LocalDate, hour: Int, minute: Int, tz: TimeZone = Sydney): Instant =
        LocalDateTime(date, LocalTime(hour, minute)).toInstant(tz)

    fun fixedClock(at: Instant): Clock = object : Clock {
        override fun now(): Instant = at
    }

    /** A seeded store whose clock is fixed at [now]. */
    fun seededStore(now: Instant = instant(LocalDate(2026, 12, 21), 0, 0)): TrackerStore =
        TrackerStore(fixedClock(now)).also { it.seedIfEmpty() }

    fun actionNamed(actions: List<Action>, name: String): Action = actions.first { it.name == name }

    fun categoryNamed(categories: List<Category>, name: String): Category = categories.first { it.name == name }

    data class Run(val date: LocalDate, val start: LocalTime, val actionName: String, val blocks: Int)

    /** The runs in fixtures/week-2026-12-14-blocks.csv. */
    val weekRuns: List<Run> by lazy {
        FixtureFiles.WEEK_2026_12_14_BLOCKS_CSV.trim().lines().drop(1).map { line ->
            val (date, start, _, action, blocks) = line.split(',')
            Run(LocalDate.parse(date), LocalTime.parse(start), action, blocks.toInt())
        }
    }

    /** Expands the fixture runs into 15-minute blocks, mapping names to the given actions. */
    fun weekBlocks(actions: List<Action>, tz: TimeZone = Sydney): List<TimeBlock> =
        weekRuns.flatMap { run ->
            val action = actionNamed(actions, run.actionName)
            val first = LocalDateTime(run.date, run.start).toInstant(tz)
            (0 until run.blocks).map { i ->
                val start = first + (i * SLOT_MINUTES).minutes
                val local = start.toLocalDateTime(tz)
                TimeBlock(local.date, local.hour * 60 + local.minute, SLOT_MINUTES, start, action.id)
            }
        }

    /** fixtures/week-2026-12-14-expected.json. */
    val expected: JsonObject by lazy {
        Json.parseToJsonElement(FixtureFiles.WEEK_2026_12_14_EXPECTED_JSON).jsonObject
    }
}

/** Fails the test if the result is a failure; for calls whose value the test doesn't need. */
fun Result<*>.ok() {
    val _ = getOrThrow()
}
