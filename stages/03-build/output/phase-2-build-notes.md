# Phase 2 build notes

| Task | Where | Notes |
|---|---|---|
| Day timeline, week grid, picker, reminder rules | core/calc: DayTimeline, WeekGrid, ActionPicker, ReminderPlanner | Pure functions; screens only call them |
| Logging actions | core/data: BlockLogger | Log one or many slots, clear; one transaction per range |
| Storage | core/data: TrackerStore + TrackerPersistence; core/db: SQLDelight 2.4.1 schema from shared/domain-model.md, SqlPersistence | Store keeps a working copy in memory and writes through. Settings stored as key/value rows |
| Screens | composeApp ui/: Today, Week, Settings, ActionPickerSheet | Bottom tabs, text glyph icons, no androidx ViewModel/navigation |
| Range select | TodayScreen | Long-press then drag, or tap to extend (SC 2.5.7); accessibility action "Select a range from here" |
| Reminders | composeApp Reminders.kt (coordinator); androidApp AndroidReminderScheduler + ReminderReceiver; iosMain IosReminderScheduler | One reminder plus one morning follow-up, recomputed on every save, settings change and permission change. Inexact alarms on Android |
| Wiring | AppModule.initKoin(platformModule); TrackerApplication (Android), MainViewController (iOS) | Android: AndroidSqliteDriver; iOS: NativeSqliteDriver, `-lsqlite3` added to project.yml |

## Decisions made while building
- Block length shows in Settings as read-only. Changing it with history in place could overlap old blocks; left for later.
- Reminders resume when the app next opens after a phone restart (no boot receiver).
- Phase 1 test warnings (unused `getOrThrow`) fixed with a `Result.ok()` test helper.
