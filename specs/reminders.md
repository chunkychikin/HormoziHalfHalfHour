# Reminders (Phase 2)

Sleep window for suppressing reminders: setting sleep_window, default 23:00-07:00 (confirmed 15 Dec 2026; user-adjustable later). The full sleep schedule is deferred.

| ID | Rule | Given | When | Then |
|---|---|---|---|---|
| REM-01 | Remind after 4 h gap | last block ends 10:00 | now 14:00 | one reminder, deep link to current slot |
| REM-02 | No reminder within gap | last block ends 10:00 | now 13:45 | none |
| REM-03 | Silent in sleep window | last block ends 20:00 | now 00:30 | none; first eligible time 07:00 |
| REM-04 | No repeat until next entry | reminder sent 14:00, nothing logged | now 16:00 | no second reminder until a new 4 h gap after an entry or 07:00 next day |
| REM-05 | Permission denied | notifications denied | open Settings | reminders shown as off with a way to enable |
