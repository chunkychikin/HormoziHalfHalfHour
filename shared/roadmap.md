# Roadmap

Each phase ends with stage 04 (QA gate) and waits for the owner's go-ahead.

| Phase | Scope | Exit criteria | Status |
|---|---|---|---|
| 0 | Plan, sheet audit, ICM workspace | Plan approved; this workspace merged | Done |
| 1 | Gradle scaffold building on Android and iOS; core/model; core/calc; in-memory repos; seed data | In-scope CALC, TIME and CAT specs pass (see phase-1-plan); both apps launch to an empty screen | Done (launch checked on Mac, 18 Dec 2026) |
| 2 | Day view, action picker, range fill, same-as-previous, week grid, 4 h reminder; SQLDelight replaces in-memory | LOG and REM specs pass; data survives restart | Done (QA 18 Dec 2026; device check pending) |
| 3 | Dashboard, week picker, deltas, trend chart, sleep panel | DASH and SLEEP specs pass; parity week renders the fixture figures | Done (QA 19 Dec 2026; device check pending) |
| 4a | Edit actions: add, rename, recolour, re-categorise, reorder, archive and restore actions and categories (brought forward from Phase 4) | CAT-11..21 pass | Built, awaiting approval (device check pending) |
| 4c | Page structure: Dashboard, New, Profile; Day, Week and Month logging; Profile skeleton | LOG-12..14, DASH-09..11 and PROF specs pass | Built, awaiting approval (device check pending) |
| 4b | Reflection, leak plans and budgets | REFL and LEAK specs pass | Not started |
| 5 | Styling: the app's visual look | To be agreed when the phase is planned | Future |
| 6 | User design: layout, flows and ease of use | To be agreed when the phase is planned | Future |

Phases 5 and 6 start after the functional work (dashboard, analytics and Phase 4b). Requested by the owner on 29 Dec 2026.
