package app.halfhalfhour.tracker

import app.halfhalfhour.tracker.data.ActionRepository
import app.halfhalfhour.tracker.data.BlockRepository
import app.halfhalfhour.tracker.data.CategoryRepository
import app.halfhalfhour.tracker.data.InMemoryTrackerStore
import app.halfhalfhour.tracker.data.SettingsRepository
import kotlinx.datetime.TimeZone
import org.koin.dsl.binds
import org.koin.dsl.module
import kotlin.time.Clock

/**
 * App wiring. Storage is in-memory until the end of Phase 2; swapping to SQLDelight
 * changes only the store binding below.
 */
val appModule = module {
    single<Clock> { Clock.System }
    single<TimeZone> { TimeZone.currentSystemDefault() }
    single { InMemoryTrackerStore(get()).also { it.seedIfEmpty() } } binds arrayOf(
        CategoryRepository::class,
        ActionRepository::class,
        BlockRepository::class,
        SettingsRepository::class,
    )
}
