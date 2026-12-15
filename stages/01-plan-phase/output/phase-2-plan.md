# Phase 2 plan: fast logging

Scope (shared/roadmap.md): day view, action picker, range fill, same-as-previous, week grid, 4 h reminder. Ends with SQLDelight replacing the in-memory store.
Exit: LOG and REM specs pass; data survives an app restart.
Not in Phase 2: dashboard, sleep panel, reflection, leak plans, category management UI, secondary tags, CSV.

## Spec IDs in scope (15)
| Area | IDs | Notes |
|---|---|---|
| LOG | 01-10 | Includes the picker parts split out of CAT-04/05 (picker shows new actions, hides archived) |
| REM | 01-05 | Scheduling rules in core/calc; delivery is platform code |

## Tasks
| # | Task | Module | Spec IDs |
|---|---|---|---|
| 1 | Navigation shell: bottom tabs Today, Week, Dashboard (placeholder), Reflect (placeholder); deep link to a date and slot | composeApp | LOG-01 |
| 2 | Day timeline model: slots for a day joined with blocks, category colours, current slot; pure and tested | core/calc | LOG-01, LOG-08 |
| 3 | Picker model: favourites, then recent, then categories by priority; search; archived hidden; pure and tested | core/calc | LOG-06, LOG-07 |
| 4 | Logging use cases: log one, replace, range fill, same-as-previous, clear (ViewModel + repository) | composeApp, core/data | LOG-02..05, LOG-08 |
| 5 | Today screen: vertical timeline, auto-scroll to now, tap to pick, long-press and drag to select a range | composeApp | LOG-01..05, LOG-08 |
| 6 | Action picker bottom sheet with search | composeApp | LOG-02, LOG-06, LOG-07 |
| 7 | Week grid: 7 x N review grid, tap a cell to edit | composeApp | LOG-09 |
| 8 | Reminder rules: next reminder time from last entry, 4 h gap, sleep window, no repeats | core/calc | REM-01..04 |
| 9 | Reminder delivery: one scheduled local notification, rescheduled on every save; Android and iOS implementations; permission state in Settings | composeApp (expect/actual) | REM-01, REM-05 |
| 10 | SQLDelight: core/db schema from shared/domain-model.md, Android and iOS drivers, Koin swap | core/db | LOG-10 |
| 11 | Tidy the 11 test warnings from Phase 1 | core/data | - |

Order: 2, 3, 8 (pure logic first), then 4, 1, 5, 6, 7, 9, 10, 11.

## Testing approach
- Pure logic (tasks 2, 3, 8) in commonTest like Phase 1.
- ViewModels tested in commonTest against the in-memory store with a fixed clock.
- Screens: a small set of Compose UI tests on Android for LOG-01, 02, 04; iOS checked by hand on the Mac.
- LOG-10 runs against SQLDelight's JVM driver in tests and by hand on both devices.

## Open questions
1. **Recent list size.** Proposed: 5 most recent actions.
2. **Range selection gesture.** Proposed: long-press a block, then drag; on release the picker opens for the whole range.
3. **Reminder mechanism.** Proposed: no background polling. Each save schedules one notification for last entry + 4 h, moved to 07:00 if it falls in the sleep window. Uses exact alarms on Android only if granted, otherwise an inexact alarm within about 10 minutes.
4. **Week grid on a phone.** 7 x 96 cells is dense. Proposed: show it with each day as a thin column and the selected day expanded; landscape shows all seven evenly.
5. **Placeholder tabs.** Proposed: Dashboard and Reflect tabs appear now with "coming soon", so navigation does not change later.
