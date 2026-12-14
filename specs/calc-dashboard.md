# Dashboard calculations (core/calc)

Formulas: shared/dashboard-maths.md. Fixture: fixtures/week-2026-12-14-*.

| ID | Rule | Given | When | Then |
|---|---|---|---|---|
| CALC-01 | Total hours = sum of block durations | fixture week | compute summary | 122 blocks, 30.5 h |
| CALC-02 | % of week logged | fixture week | compute | 0.181547619 (shown 18.2%) |
| CALC-03 | Whole-week unlogged | fixture week, now = Mon 21 Dec 00:00 | compute | 137.5 h |
| CALC-04 | Unlogged counts only elapsed time | fixture week, now = Tue 15 Dec 09:15 | compute | 2.75 h |
| CALC-05 | Category x day table | fixture week | compute | equals expected.categoryByDay and dayTotals |
| CALC-06 | Category % of logged and % of week | fixture week | compute | equals expected.categoryTotals (1e-9) |
| CALC-07 | Top category | fixture week | compute | Health & Recovery (14.5 beats 14.0) |
| CALC-08 | Top 10 actions with tie-breaks | fixture week | compute | equals expected.top10Actions in order; Errands / Commute excluded |
| CALC-09 | Top action | fixture week | compute | Doomscroll |
| CALC-10 | Empty week | no blocks | compute | totals 0, all % 0, top category and top action "-", no exception |
| CALC-11 | Categories with 0 hours still listed | fixture week | compute | Education/Upskilling row present with 0 |
| CALC-12 | Totals come from stored 15-min block durations; changing the slot-length setting never rewrites history | fixture week (122 blocks of 15 min); then slot_minutes setting changed to another value | compute | 30.5 h before and after; category totals unchanged |
| CALC-13 | Archived category/action still counted | fixture; archive Ps5 and Leaks | compute | same totals; archived items labelled |
| CALC-14 | Delta vs last week | last week = fixture, this week = fixture with Doomscroll halved | compute deltas | Leaks -6.0 h; other categories 0 h; pp of logged change for every category |
| CALC-15 | Trend series | 3 weeks, middle week empty | compute trend | 3 points per category, middle week all 0 |
