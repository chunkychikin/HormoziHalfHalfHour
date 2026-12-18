package app.halfhalfhour.tracker

import app.halfhalfhour.tracker.calc.ReminderPlanner
import app.halfhalfhour.tracker.data.TrackerStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Instant

enum class ReminderPermission { GRANTED, DENIED, UNKNOWN }

/** Posts the "what have you been doing?" notification. One per platform. */
interface ReminderScheduler {
    val permission: StateFlow<ReminderPermission>

    /** Re-reads the permission, e.g. when the app comes back to the front. */
    fun refreshPermission()

    /** Asks the system for permission, or opens system settings when it can no longer ask. */
    fun requestPermission()

    fun openSystemSettings()

    /**
     * Replaces any pending reminder with one at [at]. If it fires and nothing is logged,
     * a single follow-up goes out at [followUp] (the end of the sleep window), then nothing.
     */
    fun schedule(at: Instant, followUp: Instant)

    fun cancel()
}

/** For previews and platforms without notifications. */
class NoReminders : ReminderScheduler {
    override val permission: StateFlow<ReminderPermission> = MutableStateFlow(ReminderPermission.DENIED)
    override fun refreshPermission() = Unit
    override fun requestPermission() = Unit
    override fun openSystemSettings() = Unit
    override fun schedule(at: Instant, followUp: Instant) = Unit
    override fun cancel() = Unit
}

/** Keeps exactly one reminder scheduled: recomputed on every save, settings change and permission change. */
class ReminderCoordinator(
    private val store: TrackerStore,
    private val scheduler: ReminderScheduler,
    private val clock: Clock,
    private val tz: TimeZone,
) {
    private val next = MutableStateFlow<Instant?>(null)

    /** When the pending reminder fires, or null when reminders are off. */
    val nextReminder: StateFlow<Instant?> = next.asStateFlow()

    fun start(scope: CoroutineScope) {
        scope.launch {
            combine(store.blocks, store.settings, scheduler.permission) { blocks, settings, permission ->
                Triple(blocks, settings, permission)
            }.collect { (blocks, settings, permission) ->
                if (permission != ReminderPermission.GRANTED) {
                    scheduler.cancel()
                    next.value = null
                    return@collect
                }
                val at = ReminderPlanner.nextReminder(ReminderPlanner.lastEntryEnd(blocks), clock.now(), tz, settings)
                scheduler.schedule(at, ReminderPlanner.nextWindowEnd(at, tz, settings))
                next.value = at
            }
        }
    }
}

/** Notification copy, shared by both platforms. */
object ReminderText {
    const val TITLE = "Half Half Hour Tracker"
    const val BODY = "Nothing logged for a while. Fill in the last few hours?"
}
