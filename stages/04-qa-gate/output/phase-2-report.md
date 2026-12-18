# Phase 2 QA report (18 Dec 2026)

**Verdict: PASS WITH NOTES.** Every LOG and REM rule that can run without a device has a passing test, CI is green for Android (build and lint) and iOS (Kotlin compile for simulator and device), and data survives a restart in the SQLite test. Device feel and notification delivery are left to the owner's check.

## Acceptance items
| Item | Result | Evidence |
|---|---|---|
| LOG-01..09 | Pass | core/calc LoggingLogicTest (19), core/data BlockLoggerTest (6) |
| LOG-10 data survives restart | Pass | core/db SqlPersistenceTest `LOG_10_data_survives_restart` |
| REM-01..04 | Pass | core/calc ReminderPlannerTest (9) |
| REM-05 | Built, device check | SettingsScreen shows Off with "Turn on reminders" and "System settings" |
| Android build and lint | Pass | CI `./gradlew check :androidApp:assembleDebug` on 0e0e2b2 |
| iOS Kotlin compile | Pass | CI `:composeApp:compileKotlinIosSimulatorArm64`, `:composeApp:compileKotlinIosArm64`, `:core:db:compileKotlinIosSimulatorArm64` |
| Phase 1 tests still pass | Pass | 36 of 36 |
| No calculations in composables | Pass | Screens call DayTimeline, WeekGridBuilder, ActionPicker, TimeMath; only list/pixel lookups in UI |
| No hard-coded 15/96/168 | Pass | grep: only Settings.DEFAULT_SLOT_MINUTES and test fixtures |
| No personal names in code | Pass | grep clean |
| Scope | Pass | No secondary tags, CSV, sleep schedule or 30-min reminders |

## Test counts
73 tests, 0 failures (36 Phase 1 + 37 Phase 2).

## Notes (not blocking)
1. One deprecation warning: `rememberModalBottomSheetState` signature (ActionPickerSheet.kt:60).
2. Reminders are not rescheduled after a phone restart until the app opens.
3. Block length is read-only in Settings.
4. The Xcode project must be regenerated (`xcodegen`) to pick up `-lsqlite3`.
