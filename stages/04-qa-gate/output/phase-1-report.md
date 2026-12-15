# Phase 1 QA report (15 Dec 2026)

**Verdict: PASS WITH NOTES.** All 35 in-scope spec IDs have passing tests, CI is green, and the parity week matches the sheet. iOS launch and the Android emulator launch are left to the owner's Mac.

## Acceptance items
| Item | Result | Evidence |
|---|---|---|
| Gradle scaffold builds | Pass | CI run on 6411ff9: `./gradlew check :androidApp:assembleDebug` BUILD SUCCESSFUL |
| Shared UI compiles for Android and iOS | Pass | CI tasks `:composeApp:compileAndroidMain`, `:composeApp:compileKotlinIosSimulatorArm64` |
| CALC-01..15 | Pass | core/calc WeekSummaryTest (13), ComparisonTest (2) |
| TIME-01..10 | Pass | core/calc TimeMathTest (8); core/data BlockRulesTest TIME_09, TIME_10 |
| CAT-01..10 (CAT-04/05 data side) | Pass | core/data CategoryRulesTest (9); core/calc CategoryColorsTest CAT_10 |
| Parity with the sheet | Pass | CALC_01..09 assert 122 blocks, 30.5 h, 18.15%, 137.5 h, category x day, top category, top 10 order against specs/fixtures/week-2026-12-14-expected.json |
| DST, Sydney, midnight | Pass | TIME_03 (92 slots), TIME_04 (100 slots), TIME_05 (167/169 h), TIME_06 (23:45 block) |
| Contrast and dark mode colours | Pass (maths) | CAT_10 checks 14 colours in both themes; rendering not checked on a device |
| User-extensible, archive keeps history | Pass | CAT_04, CAT_05, CALC_13 |
| No calculations in composables | Pass | Only `allCategories().size` in App.kt:36 (placeholder count) |
| No hard-coded 15/96/168 | Pass | grep: only `Settings.DEFAULT_SLOT_MINUTES` and test fixtures |
| Scope | Pass | No secondary tags, CSV, reminders or UI screens built |

## Build and test results
- Core tests: 36 run, 36 passed, 0 failed (JVM, CI and local).
- Android: debug APK assembles; lint passes.
- iOS: Kotlin compiles for the simulator in CI; app link and launch not run (needs a Mac).

## Defects and notes (by severity)
1. **Medium: iOS and Android launch not verified.** Repro: on the Mac, `cd iosApp && xcodegen`, run on a simulator; `./gradlew :androidApp:installDebug` on the emulator. Expected: "Half Half Hour Tracker" and "5 categories ready".
2. **Low: core tests do not run on iOS in CI.** `./gradlew iosSimulatorArm64Test` on the Mac covers it; a macOS CI job would cost paid minutes.
3. **Low: 11 compiler warnings in core/data tests** ("unused return value of getOrThrow"). No effect on results; tidy in Phase 2.
4. **Note: stage 02 and 03 ran in one pass** because tests could not compile before the scaffold existed.

## Must fix before Phase 2
Nothing blocking. Item 1 is the owner's launch check.
