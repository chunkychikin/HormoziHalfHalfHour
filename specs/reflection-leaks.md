# Reflection and leaks (Phase 4)

Leak = action in a category with is_leak.

| ID | Rule | Given | When | Then |
|---|---|---|---|---|
| REFL-01 | Day reflection shows leaks | fixture, Mon 14 Dec | open day reflection | leak hours 7.25; top leak actions Doomscroll 5.25, Ps5 2.0 |
| REFL-02 | Week reflection | fixture week | open week reflection | leak hours 14.0; Doomscroll 12.0, Ps5 2.0 |
| REFL-03 | Answers saved | answer 3 prompts | save, reopen | same answers; one record per day or week |
| REFL-04 | Past reflections | 2 saved | open list | both listed newest first |
| LEAK-01 | If-then plan | Doomscroll | save "If I open it after 22:00, then put phone in kitchen" | shown on leak plans and in reflection |
| LEAK-02 | Weekly budget vs actual | Doomscroll budget 5 h, fixture week | dashboard | 12.0 h of 5 h, over by 7.0 h, highlighted |
| LEAK-03 | Under budget | Ps5 budget 3 h | dashboard | 2.0 h of 3 h, not highlighted |
| LEAK-04 | No budget | Idle / Distracted | dashboard | no budget row |
| LEAK-05 | User-defined leak category | new category with is_leak | log blocks | counted in leak hours |
