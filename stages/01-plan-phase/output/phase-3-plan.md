# Phase 3 plan: dashboard, trends, sleep

Scope (shared/roadmap.md): dashboard, week picker, deltas, trend chart, sleep panel.
Exit: DASH and SLEEP specs pass; the parity week renders the fixture figures.
Not in Phase 3: reflection, leak plans and budgets, category management UI (Phase 4); sleep schedule, disrupted-sleep flag, ideal sleep time, CSV (deferred).

## Spec IDs in scope (13)
| Area | IDs | Notes |
|---|---|---|
| DASH | 01-07 | The numbers already come from CALC-01..15 (Phase 1). These specs cover models and screens |
| SLEEP | 01-06 | New pure maths in core/calc. Ratings use the existing sleep_rating table |

## Tasks
| # | Task | Module | Spec IDs |
|---|---|---|---|
| 1 | Sleep stats: runs of contiguous is_sleep blocks, wake-date attribution, night hours from the longest run per wake date (naps excluded), bed and wake from that run, bed/wake standard deviation across midnight, quality average skipping unrated nights | core/calc | SLEEP-01..06 |
| 2 | Week list: weeks from the first logged week to the current one, newest first | core/calc | DASH-01 |
| 3 | Chart models: donut slices (non-zero categories; legend keeps 0 h ones), stacked bar segments per day, trend series per category | core/calc | DASH-03, 04, 06 |
| 4 | Display formatting: hours, percent, signed deltas (h and pp), "-" for no data | core/calc | DASH-02, 05, SLEEP-05 |
| 5 | Sleep rating storage: repository, store and SQLite write-through | core/data, core/db | SLEEP-06 |
| 6 | Dashboard tab: week picker and headline figures (total, % logged, unlogged, top category, top action) | composeApp | DASH-01, 02 |
| 7 | Donut and stacked bar charts in Compose Canvas, with legends and text labels (not colour alone) | composeApp | DASH-03, 04, 07 |
| 8 | This week vs last week: delta per category in hours and percentage points | composeApp | DASH-05 |
| 9 | Trends view: line per category across weeks | composeApp | DASH-06 |
| 10 | Sleep panel: hours per night, bed and wake, consistency, optional 1-5 rating per night | composeApp | SLEEP-01..06 |
| 11 | Chart colour contrast in light and dark | core/calc | DASH-07 |
| 12 | Phase 2 follow-ups: picker deprecation warning; anything from the owner's device check | composeApp | - |

Order: 1, 2, 3, 4, 11 (pure, tested), then 5, 6, 7, 8, 9, 10, 12.

## Testing approach
- Tasks 1-4 and 11 in commonTest against the fixture week, like Phases 1-2. DASH-02 and DASH-04 reuse expected.json (30.5 h, 18.2%, Mon 21.75 h, Tue 8.75 h).
- Sleep: SLEEP-01 (14 Dec = 5.25 h; naps excluded), SLEEP-03 (bed 02:45, wake 08:00), SLEEP-04 (23:00, 23:30, 00:30 gives about 37 min).
- Rating storage: jvmTest against file SQLite, like LOG-10.
- Screens: CI compile for Android and iOS; owner checks on device.

## Decisions taken without asking (spec reading)
- Any is_sleep action continues a run; an empty or non-sleep slot ends it.
- The sleep panel shows the 7 wake dates of the selected week, so Sunday-night sleep that ends on Monday belongs to the new week.
- Charts are custom Canvas, per shared/architecture.md (no chart library).

## Decisions (19 Dec 2026, owner)
1. Dashboard is a fourth tab (Today, Week, Dashboard, Settings) with a This week / Trends switch.
2. Consistency: times before 12:00 count as the next day (00:30 = 24:30) for bed and wake standard deviation. Pending owner confirmation after an example.
3. Sleep quality: 1-5 taps per night in the sleep panel, optional.
4. Trends: every week since the first logged one, scrolling sideways past 12 weeks.
5. Naps do not count towards night sleep hours; the longest run per wake date is the night (SLEEP-01 updated to 5.25 h for 14 Dec).
6. Bed and wake come from the longest run. Wake-date attribution across Mon-Sun is fine as long as it is consistent.
