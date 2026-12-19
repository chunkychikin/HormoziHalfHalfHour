# Sleep (Phase 3, naive)

Sleep = blocks whose action has is_sleep. A sleep run is contiguous sleep blocks. A run belongs to the local date it ends on (wake date). The longest run for a wake date is that night's sleep; shorter runs are naps and do not count towards night sleep hours (owner, 19 Dec 2026). Category and action totals (CALC) still count every sleep block.

| ID | Rule | Given | When | Then |
|---|---|---|---|---|
| SLEEP-01 | Night hours per wake date | fixture week | sleep stats | 14 Dec: 5.25 h (longest run 02:45-08:00); the 10:15-15:00 and 15:30-17:00 runs are naps and excluded |
| SLEEP-02 | Run across midnight | sleep 23:00 Mon to 07:00 Tue | stats | 8 h on Tue |
| SLEEP-03 | Bed and wake time | fixture 14 Dec | stats | longest run 02:45-08:00 gives bed 02:45, wake 08:00 |
| SLEEP-04 | Consistency | bed times 23:00, 23:30, 00:30 over 3 nights | std dev | computed across midnight (00:30 treated as 24:30), population std dev about 37 min |
| SLEEP-05 | Too little data | 1 night | std dev | shown as "-" |
| SLEEP-06 | Quality rating optional | no rating for a night | averages | night excluded from quality average, included in hours |
