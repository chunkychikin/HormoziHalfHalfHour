# Architecture

## Stack
Kotlin Multiplatform, Compose Multiplatform UI, Koin DI, kotlinx.coroutines/Flow, kotlinx-datetime, MVVM per screen. Charts: custom Compose Canvas. Storage: in-memory repositories, then SQLDelight. Pin latest stable versions in gradle/libs.versions.toml at scaffold time.

## Modules
| Module | Contains | May depend on |
|---|---|---|
| core/model | Plain data classes | nothing |
| core/calc | Pure functions: dashboard maths, week and DST maths, sleep stats, leak budgets, reminder timing | core/model |
| core/data | Repository interfaces, in-memory implementations, seed data | core/model |
| core/db | SQLDelight schema, migrations, repository implementations (end of Phase 2) | core/data |
| composeApp | Compose UI, ViewModels, Koin wiring, navigation, notifications (expect/actual) | core/* |
| iosApp | Xcode host for the Compose UI | composeApp |

## Rules
- core/calc has no coroutines, no I/O, no platform code. It takes lists and a clock/time zone and returns values.
- ViewModels call repositories for data and core/calc for numbers. Composables only render.
- Time comes from an injected Clock and TimeZone so tests can fix "now".
- Platform code only for notifications in the MVP.
