# Phase 3 build notes

| Task | Where | Notes |
|---|---|---|
| Week list, donut, day bars, trend, deltas | core/calc Dashboard.kt | Shapes come with fractions, so screens only draw |
| Formatting | core/calc Format.kt | 2-decimal hours, 1-decimal % and pp, signed with "−", "-" for none |
| Sleep | core/calc SleepStats.kt | Runs → nights (longest run per wake date; naps excluded); anchor-method average and population SD, offsets wrapped into ±12 h |
| Chart colours | core/calc CategoryColors.chart | Base hue darkened/lightened to 3:1 against the theme background |
| Ratings | core/data SleepRatingRepository, TrackerStore; core/db sleep_rating queries | Optional, 1-5, cleared by tapping the chosen star again |
| Screens | composeApp DashboardScreen.kt, Charts.kt | Fourth tab; This week / Trends chips; Canvas charts with text legends and per-chart descriptions for screen readers |

## Decisions made while building
- Deltas are hidden with a note when last week has no data.
- Trends scroll sideways after 12 weeks and open at the newest week.
- Top 10 actions are listed under the charts (the sheet had them).
