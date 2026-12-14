# Categories and actions

Rules are core/data and core/calc (Phase 1); the management screen is Phase 4.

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
