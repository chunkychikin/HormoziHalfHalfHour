# Dashboard screen (Phase 3)

Numbers come from core/calc (CALC specs); these specs cover the screen.

| ID | Rule | Given | When | Then |
|---|---|---|---|---|
| DASH-01 | Week picker | blocks in 3 weeks | open picker | weeks listed newest first from first logged week to current; no "create week" step |
| DASH-02 | Headline figures | fixture week | open dashboard | 30.5 h, 18.2%, unlogged, Health & Recovery, Doomscroll |
| DASH-03 | Category split donut | fixture week | render | 4 slices labelled with hours; the 0 h category appears in the legend only |
| DASH-04 | Stacked bar per day | fixture week | render | 7 bars, Mon 21.75 h, Tue 8.75 h, others empty |
| DASH-05 | Last week deltas | two weeks of data | render | delta per category in hours and percentage points, sign shown |
| DASH-06 | Trend chart | 3+ weeks | open Trends | line per category over all weeks |
| DASH-07 | Dark mode | dark theme | render | all text and chart colours meet AA contrast |
