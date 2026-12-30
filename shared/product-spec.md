# Product spec

Canonical source for scope and decisions. Full working plan: the Phase 0 plan doc (linked in README).

## Goal
Replace the "half half hour" Google Sheet with a fast, one-handed mobile logger and a weekly dashboard that closes the loop (reflection, leak handling).

## In the MVP
- Day view logging in blocks (default 15 min), range fill, "same as previous", week grid.
- Weekly dashboard with every sheet figure and both charts; week picker; this week vs last week; overall trend.
- Naive sleep panel: hours from sleep blocks, optional 1-5 quality rating, bed/wake standard deviation.
- Reflection (day and week), leak if-then plans and weekly budgets.
- Category and action management: fully user-defined, user-set priority, archive keeps history. Opened with "Edit actions" from the logging sheet and Logging settings.
- One reminder after 4 h with no entry, never during sleep hours.

## Page structure (decided 31 Dec 2026)
| Tab | What it is for | Order on the page |
|---|---|---|
| Dashboard (opens first) | Overview of the chosen period | period, one takeaway, category ring, leaks and logged, then folded details |
| New | Logging, in Day (default), Week or Month view | view button and gear, period, blocks |
| Profile | Account and admin; a skeleton until accounts exist | name and picture, Settings, App details, Log out |

Logging-only settings (Edit actions, block length) sit behind the gear on the logging screen. Reminders and the sleep window are app settings, under Profile.

## Decisions (15 Dec 2026)
| Topic | Decision |
|---|---|
| Categories | User-extensible; seeds are only a starting point |
| Passive productive, Gaming, people time | Seeded with defaults; user decides where they live |
| Unlogged hours | Only time that has passed |
| Top category | Naive: sleep counts like any category |
| Sleep hours source | Blocks whose action has is_sleep = true |
| Reminders | 4 h gap, outside sleep hours; no 30-minute prompts |
| Time zone for tests | Australia/Sydney |
| Storage | In-memory repositories first; SQLDelight at end of Phase 2 |
| Week | Monday to Sunday, by local date |

## Deferred (do not build)
- Secondary tags / multi-tasking
- Sleep schedule and disrupted-sleep flag (more than 30 min off schedule)
- "Ideal sleep time" in rankings
- CSV import and export
- Cloud sync, widgets, watch apps, Health Connect / HealthKit import, screen-time import, AI summary
