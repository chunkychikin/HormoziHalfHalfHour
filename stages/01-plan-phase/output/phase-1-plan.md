# Phase 1 plan: foundation

Scope (shared/roadmap.md): Gradle scaffold building on Android and iOS; core/model; core/calc; in-memory repositories; seed data.
Exit: all in-scope CALC, TIME and CAT specs pass; both apps launch to an empty screen.
Not in Phase 1: any real UI, SQLDelight, notifications, sleep/leak/reflection maths, and everything in the Deferred list.

## Spec IDs in scope (35)
| Area | IDs | Notes |
|---|---|---|
| CALC | 01-15 | All pure maths, including deltas (14) and trend (15) |
| TIME | 01-10 | TIME-10 (no future blocks) is enforced in the block repository |
| CAT | 01-03, 06-10 full; 04, 05 repository part only | "Appears in picker" / "not offered in picker" become "returned / not returned by activeActions()"; the picker checks move to LOG-06 in Phase 2 |

## Tasks
| # | Task | Module | Spec IDs |
|---|---|---|---|
| 1 | Scaffold: KMP project with composeApp (Android + iOS), iosApp, core/model, core/calc, core/data; version catalog; `./gradlew check` runs commonTest; GitHub Actions workflow for PRs | root, .github | exit criterion |
| 2 | Domain types: CategoryId, ActionId, Category, Action, TimeBlock (localDate, startMinute, durationMinutes, startInstant, actionId), Settings, WeekStart | core/model | - |
| 3 | Fixture plumbing: Gradle task generates a Kotlin test source from specs/fixtures/*.csv and *.json, so fixtures have one home | core/calc build | used by CALC, CAT |
| 4 | Week and day maths: weekOf, weekHours, hoursElapsed, slotsFor(day) with DST, block-to-day assignment, currentSlot | core/calc | TIME-01..08 |
| 5 | Weekly summary: totals, % of week, unlogged (elapsed), category x day, category %, top category, top 10 with priority tie-breaks, empty week | core/calc | CALC-01..13 |
| 6 | Comparison: week-over-week deltas and trend series | core/calc | CALC-14, 15 |
| 7 | Accessible colours: derive light/dark fills and text colour meeting 4.5:1 | core/calc | CAT-10 |
| 8 | Repository interfaces + in-memory implementations (Flow): categories, actions, blocks, settings. Rules: unique active names, delete only without history, archive, one block per instant, no future blocks, time zone change keeps stored instants | core/data | CAT-02..09, TIME-09, TIME-10 |
| 9 | Seed loader, idempotent, from shared/domain-model.md seed table | core/data | CAT-01 |
| 10 | App shell: Koin wiring of repositories and a clock/time zone; empty home screen on Android and iOS | composeApp, iosApp | exit criterion |

Order: 1, 2, 3, then 4-7 (any order), 8, 9, 10.

## Decisions (approved 15 Dec 2026)
1. **iOS:** the owner has a Mac with Xcode; iOS is built and launched locally.
2. **CI:** a GitHub Actions workflow runs `./gradlew check` on Ubuntu for every PR (added in task 1).
3. **Package ID:** `app.halfhalfhour.tracker`.
4. **Minimum versions:** Android minSdk 26, iOS 16.

## Spec gaps found
- CAT-04 and CAT-05 mix repository and picker behaviour; split as above. No spec change needed if this plan is approved.
- CALC-14 says "pp of logged change for every category" without values; stage 02 will compute them from the fixture and list them in phase-1-tests.md for review.
