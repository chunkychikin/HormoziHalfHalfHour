package app.halfhalfhour.tracker

import app.halfhalfhour.tracker.data.ActionRepository
import app.halfhalfhour.tracker.data.BlockLogger
import app.halfhalfhour.tracker.data.BlockRepository
import app.halfhalfhour.tracker.data.CategoryRepository
import app.halfhalfhour.tracker.data.SettingsRepository
import app.halfhalfhour.tracker.data.SleepRatingRepository
import app.halfhalfhour.tracker.data.TrackerPersistence
import app.halfhalfhour.tracker.data.TrackerStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.datetime.TimeZone
import org.koin.core.module.Module
import org.koin.core.context.startKoin
import org.koin.dsl.binds
import org.koin.dsl.module
import kotlin.time.Clock

/**
 * App wiring. Each platform adds a module that provides [TrackerPersistence] (SQLite) and a
 * [ReminderScheduler].
 */
val appModule = module {
    single<Clock> { Clock.System }
    single<TimeZone> { TimeZone.currentSystemDefault() }
    single { TrackerStore(get(), get<TrackerPersistence>()).also { it.seedIfEmpty() } } binds arrayOf(
        CategoryRepository::class,
        ActionRepository::class,
        BlockRepository::class,
        SettingsRepository::class,
        SleepRatingRepository::class,
    )
    single { BlockLogger(get()) { TimeZone.currentSystemDefault() } }
    single { ReminderCoordinator(get(), get(), get(), get()) }
    single { app.halfhalfhour.tracker.ui.LogController(get(), get()) }
    single { app.halfhalfhour.tracker.ui.OptionsController(get()) }
}

private var koinStarted = false

/** Starts dependency injection and the reminder loop once per process. */
fun initKoin(platformModule: Module) {
    if (koinStarted) return
    koinStarted = true
    val koin = startKoin { modules(appModule, platformModule) }.koin
    koin.get<ReminderCoordinator>().start(CoroutineScope(SupervisorJob() + Dispatchers.Default))
}
