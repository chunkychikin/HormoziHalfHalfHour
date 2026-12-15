# Phase 1 build notes

## What was built
| Task | Result |
|---|---|
| 1 Scaffold | Gradle 9.6.1 wrapper, version catalog (Kotlin 2.5.0, Compose Multiplatform 1.13.0, AGP 9.4.0, compileSdk 37.1, kotlinx-datetime 0.8.0, coroutines 1.11.0, Koin 4.2.2). Modules: core/model, core/calc, core/data, core/testing, composeApp (KMP library), androidApp, iosApp. CI in .github/workflows/ci.yml |
| 2 Domain types | core/model: CategoryId, ActionId, Category, Action, TimeBlock, Settings |
| 3 Fixture plumbing | core/testing generates `FixtureFiles` from specs/fixtures; `Fixtures` helper expands runs into blocks |
| 4 Week and day maths | core/calc `TimeMath`: weekStartOf, weekHours, hoursElapsed, slotsFor (DST-aware), currentSlot, blockAt, dayIndex |
| 5 Weekly summary | core/calc `WeekSummaryCalculator` |
| 6 Comparison | core/calc `Comparison.deltas`, `Comparison.trend` |
| 7 Colours | core/calc `CategoryColors.palette` (WCAG 4.5:1 in light and dark) |
| 8 Repositories | core/data interfaces + `InMemoryTrackerStore` with all naming, archive, delete, future-block and one-block-per-instant rules |
| 9 Seed | core/data `SeedData.Default` (5 categories, 25 actions), `seedIfEmpty()` |
| 10 App shell | composeApp: Koin wiring, placeholder home screen, Android `MainActivity` in androidApp, iOS `MainViewController`; iosApp via XcodeGen `project.yml` |

## Test results (this environment)
`./gradlew jvmTest` on core modules: 36 tests, 0 failures.

## Deviations from the plan
- core/testing is a sixth module, test-only, so fixtures and seeds are shared by calc and data tests without duplication.
- Core modules target JVM + iOS (no Android target); the Android app consumes their JVM artifacts. This keeps the core free of the Android plugin.
- Compose Multiplatform 1.13 needs compileSdk 37.1, which needs AGP 9; AGP 9 no longer allows the Android app inside the KMP module, so the app shell lives in androidApp (first CI run caught this).
- iosApp is generated with XcodeGen instead of a committed .xcodeproj, so the project file never drifts.
- iOS targets are arm64 device and Apple Silicon simulator only; an Intel Mac simulator (iosX64) is not configured.

## Not verified here
This environment cannot reach Google's Maven repository, so the Android app and Compose UI were not compiled here. CI on the PR compiles them; iOS needs the owner's Mac.
