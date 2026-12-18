# Phase 2 design decisions (18 Dec 2026)

Method: the ux-design-assessment rubric (D1 task efficiency, D2 input clarity, D3 feedback, D4 hierarchy, D5 consistency, D6 accessibility WCAG 2.2 AA, D7 overall). No mobile profile exists yet, so the default weights apply: 20/15/15/15/10/15/10. Scores are 1-5 per option, judged from the design description (no screens yet), so confidence is Medium throughout.

| Question | Option | D1 | D2 | D3 | D4 | D5 | D6 | D7 | Weighted |
|---|---|---|---|---|---|---|---|---|---|
| 1 Recent list | 3 recent | 3 | 4 | 4 | 4 | 4 | 4 | 3 | 3.70 |
| | **5 recent, one chip row** | 5 | 4 | 4 | 4 | 4 | 4 | 4 | **4.20** |
| | 8 recent, two rows | 3 | 3 | 3 | 3 | 4 | 4 | 3 | 3.25 |
| 2 Range select | Long-press + drag only | 4 | 3 | 4 | 4 | 4 | 1 | 3 | 3.30 (gate: fails SC 2.5.7) |
| | Select mode, tap start, tap end | 3 | 4 | 4 | 4 | 4 | 5 | 3 | 3.85 |
| | **Long-press, then drag or tap to extend** | 5 | 4 | 4 | 4 | 4 | 5 | 5 | **4.45** |
| 3 Reminders | **One notification, rescheduled on every save** | 5 | 4 | 4 | 4 | 5 | 4 | 5 | **4.40** |
| | Periodic background check | 3 | 4 | 3 | 4 | 4 | 4 | 2 | 3.45 |
| 4 Week grid | Selected day expanded, others thin | 3 | 3 | 3 | 3 | 2 | 3 | 3 | 2.90 |
| | **Full 7-column grid, 24 dp rows, short labels** | 4 | 4 | 4 | 4 | 5 | 4 | 4 | **4.10** |
| | 3-day pager | 3 | 4 | 4 | 4 | 3 | 4 | 3 | 3.60 |
| 5 Future tabs | "Coming soon" tabs now | 2 | 2 | 2 | 3 | 4 | 4 | 2 | 2.65 |
| | **Add each tab when its screen is built** | 4 | 4 | 4 | 4 | 4 | 4 | 4 | **4.00** |

## Decisions and why
1. **5 recent actions in one horizontal chip row**, after favourites and without duplicates. Five fits one thumb-reachable row (Fitts) and keeps the choice small (Hick); eight needs a second row and scanning.
2. **Long-press a block to start a range, then drag or tap another block to extend it**, then "Log N blocks". Drag-only fails WCAG 2.2 SC 2.5.7 (dragging movements need a single-pointer alternative), which caps the design at "Needs work". The tap alternative also suits one-handed use when the range runs off screen.
3. **One local notification, rescheduled on every save**, for last entry end + 4 h, moved to 07:00 if it falls in the sleep window. If that time has already passed when the app recomputes, it rolls to the next 07:00, so it never repeats. No background polling: periodic checks are throttled on both platforms (iOS background refresh is not guaranteed) and drain battery. Android uses an inexact alarm, so no exact-alarm permission is needed; a few minutes' drift does not matter for a 4 h nudge.
4. **Full 7-column grid** like the sheet: 7 columns of about 45 dp on a 360 dp phone, 24 dp rows (meets SC 2.5.8 target size), hour labels on the left, and a short action label at the start of each run so colour is not the only signal (SC 1.4.1). Tap a cell to edit. The expanded-day option duplicates the day view and breaks the sheet's layout that the brief asks to mirror.
5. **Add each tab when its screen exists.** Phase 2 ships Today, Week and Settings. "Coming soon" tabs are dead ends (Nielsen #3, #8); bottom navigation works with 3-5 items, so adding Dashboard and Reflect later is cheap.
