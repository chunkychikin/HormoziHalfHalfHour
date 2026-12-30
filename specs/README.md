# Specs

Behaviour specs are the source for tests. Each rule has an ID (AREA-NN); stage 02 writes one or more tests per ID, named after it.

## Format
Each spec: ID, phase, rule, then Given / When / Then. Fixture files are named in the Given line.
Default test setup: time zone Australia/Sydney, slot length 15 min, seed data from shared/domain-model.md.

## Index
| File | IDs | Phase |
|---|---|---|
| calc-dashboard.md | CALC-01..15 | 1 |
| time.md | TIME-01..10 | 1 |
| categories.md | CAT-01..21 | 1 (rules), 4 (Edit actions, CAT-11..21, brought forward) |
| logging.md | LOG-01..14 | 2 |
| reminders.md | REM-01..05 | 2 |
| dashboard-ui.md | DASH-01..11 | 3 |
| profile.md | PROF-01..04 | 4 (skeleton) |
| sleep.md | SLEEP-01..06 | 3 |
| reflection-leaks.md | REFL-01..04, LEAK-01..05 | 4 |

## Fixtures
| File | What |
|---|---|
| fixtures/week-2026-12-14-blocks.csv | Real week from the sheet as runs of blocks (122 blocks, Mon and Tue only) |
| fixtures/week-2026-12-14-expected.json | Every dashboard figure the sheet calculated for that week |
