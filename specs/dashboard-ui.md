# Dashboard screen (Phase 3)

Numbers come from core/calc (CALC specs); these specs cover the screen.

| ID | Rule | Given | When | Then |
|---|---|---|---|---|
| DASH-01 | Period picker | blocks in 3 weeks | open the one period button | "All weeks" (trend), then weeks newest first from the first logged week to the current one; no "create week" step |
| DASH-02 | Logged figure | fixture week | open dashboard | a small card under the split: 30 h 30 min and % of the week (so far, while it is in progress) |
| DASH-03 | Category ring | fixture week | render | 4 slices, biggest first from the top, the biggest named in the middle; a key lists name and %; empty categories are left out |
| DASH-04 | Stacked bar per day | fixture week | render | 7 bars, Mon 21:45, Tue 8:45, others empty |
| DASH-05 | Last week deltas | two weeks of data | render | delta per category in hours and percentage points, sign shown |
| DASH-06 | Trend chart | 3+ weeks | open Trends | line per category over all weeks |
| DASH-07 | Dark mode | dark theme | render | all text and chart colours meet AA contrast |
| DASH-08 | Leaks figure | fixture week | open dashboard | a small card: time in leak categories and % of logged time |
| DASH-09 | One takeaway | see dashboard-maths.md | open dashboard | exactly one point at the top: leaks up or down, leaks high, or the biggest focus; "Log now" when nothing is logged |
| DASH-10 | Fair comparison | Wednesday 10:00, two weeks of data | compare | against last week up to Wednesday 10:00; a finished week against the whole week before |
| DASH-11 | Simple first screen | blocks logged | open dashboard | takeaway, ring, two figures; comparison, by day, top actions and sleep start closed |
