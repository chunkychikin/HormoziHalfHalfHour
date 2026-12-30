# Categories and actions

Rules are core/data and core/calc (Phase 1). CAT-11 onwards cover the Edit actions screen, brought forward from Phase 4.

| ID | Rule | Given | When | Then |
|---|---|---|---|---|
| CAT-01 | Seeds load once | fresh install | start app | 5 categories, 25 actions as in shared/domain-model.md; second start adds nothing |
| CAT-02 | Rename keeps history | fixture; rename Doomscroll to Scrolling | compute summary | same totals, top action "Scrolling" |
| CAT-03 | Move action moves its history | fixture; move Ps5 to Life / Admin | compute | Leaks 12.0 h, Life / Admin 2.25 h |
| CAT-04 | User can add category and action | new category "Creative", action "Guitar" | log a block | appears in picker and summary |
| CAT-05 | Archive hides from picker, not history | archive Ps5 | open picker / compute fixture | Ps5 not offered; still in totals |
| CAT-06 | Delete only without history | delete Ps5 (has blocks); delete new unused action | try | first refused with "archive instead"; second removed |
| CAT-07 | Unique names | active action "Work" exists | add "work" | refused |
| CAT-08 | Priority orders lists and ties | swap priority of Health and High-Leverage | compute fixture top 10 | Walking/PoGo now ranks above Work |
| CAT-09 | Logic uses flags, not names | rename "Sleep" to "Rest" | compute sleep stats | still counted as sleep |
| CAT-10 | Accessible colours | any colour_hex | derive fills | text contrast at least 4.5:1 in light and dark theme |
| CAT-11 | Edit list shows everything offered | an empty category exists | open Edit actions | active categories by priority, empty ones included, each with its active actions by priority |
| CAT-12 | Reorder actions | Life / Admin: Errands, Social, ... | drag Social to the top, or tap its handle and choose Move to top, up, down or bottom | Social first in the edit list and the picker; archived neighbours are passed over; no change at the ends |
| CAT-13 | Reorder categories | seeds | tap its reorder button, Move up | Health & Recovery first in the picker, dashboard and week grid |
| CAT-14 | Changing category goes to the end | move Ps5 to Life / Admin | open picker | Ps5 is last in Life / Admin |
| CAT-15 | Restore archived items | Ps5 archived | restore | offered again; refused if an active action took the name |
| CAT-16 | Delete only from the archive | archived: Ps5 (has blocks), Typo (none) | open the archived list | Delete is offered for Typo only |
| CAT-17 | Two ways in | app open | open the logging sheet, or the gear on the logging screen | "Edit actions" is to the right of the "Repeat" button, and in Logging settings; closing returns to the same place |
| CAT-18 | Order survives restart | actions and categories reordered | reopen app | same order |
| CAT-19 | Colour choices are accessible | every colour offered | derive fills and chart colours | text contrast at least 4.5:1 in both themes; chart colours at least 3:1 on the background, and every pair clearly different |
| CAT-20 | Undo archive | Ps5 active | archive it, tap Undo | offered again in its category |
| CAT-21 | Swipe to delete | Ps5 (has blocks), Typo (none) | swipe the row left, confirm | nothing changes before the confirmation; Typo is deleted; Ps5 is archived, its logged time still counts, and Undo is offered |
