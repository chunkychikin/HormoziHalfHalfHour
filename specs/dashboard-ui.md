# Dashboard screen (Phase 3)

Numbers come from core/calc (CALC specs); these specs cover the screen.

| ID | Rule | Given | When | Then |
|---|---|---|---|---|
| DASH-01 | Week picker | blocks in 3 weeks | open picker | weeks listed newest first from first logged week to current; no "create week" step |
| DASH-02 | Headline figures | fixture week | open dashboard | 30 h 30 min, % of the week so far, 18.2% of the full week, time not logged, Health & Recovery, Doomscroll. A finished week shows only the full-week % |
| DASH-03 | Category split bars | fixture week | render | 4 bars, biggest first, labelled with time and % of logged; the empty category is named in one line under them |
| DASH-04 | Stacked bar per day | fixture week | render | 7 bars, Mon 21:45, Tue 8:45, others empty |
| DASH-05 | Last week deltas | two weeks of data | render | delta per category in hours and percentage points, sign shown |
| DASH-06 | Trend chart | 3+ weeks | open Trends | line per category over all weeks |
| DASH-07 | Dark mode | dark theme | render | all text and chart colours meet AA contrast |
| DASH-08 | Leaks up front | fixture week | open dashboard | total time in leak categories, its % of logged time, and the change from last week when last week has data |
