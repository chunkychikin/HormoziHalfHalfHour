# Dashboard maths

Canonical formulas. Everything is computed in core/calc from a list of blocks; nothing in the UI.

Notation: a week W is Monday 00:00 to next Monday 00:00 local time. A logged block b has duration d(b) and action a(b).

| Figure | Formula |
|---|---|
| Hours, category c, day D | sum of d(b) for blocks on D whose action is in c |
| Category total | sum over the 7 days |
| Total logged | sum of d(b) over all blocks in W |
| Week length | real hours in W from the time zone (168, or 167/169 in a DST week) |
| % of week logged | total / week length |
| Hours elapsed | hours from start of W to now, capped at week length |
| Unlogged | hours elapsed - total (time that has passed only) |
| % of logged (category or action) | its hours / total; 0 when total is 0 |
| % of week (category) | category total / week length |
| Top category | highest total; ties by category priority; "-" when total is 0 |
| Top 10 actions | actions with hours > 0, by hours desc, ties by category priority then action priority, first 10 |
| Top action | row 1 of top 10, or "-" |
| Delta vs last week | this week - previous week, per category, hours and percentage points of logged |
| Trend | category totals per week, every week from the first logged block to the current week |
| Leak budget | per leak action: hours this week vs weekly_budget_minutes / 60; over when hours > budget |
| Sleep hours, night | sum of is_sleep blocks attributed to wake date (see specs/sleep.md) |

Display: time as hours and minutes (30 h 30 min; 21:45 in tight spaces). Every percentage says what it is a share of. Percentages to 1 decimal. Do not round before summing.

## The one takeaway (DASH-09)
Leak share = leak hours / logged hours. "Before" is the same point last week (DASH-10). The first rule that fits wins:
1. Nothing logged: prompt to log.
2. Leak share up by 5 points or more: work on this, naming the biggest leak.
3. Leak share down by 5 points or more: going well.
4. Leak share 10% or more: work on this, naming the biggest leak.
5. Otherwise: going well, naming the biggest action that is neither a leak nor sleep.

Rules 2 and 3 need at least 4 h logged on both sides, because shares of less time swing too much.
