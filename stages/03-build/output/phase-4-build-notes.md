# Phase 4 build notes

## 4a: Edit actions (29 Dec 2026)

Brought forward at the owner's request after testing on Android. Planned, tested and built as one slice in one PR rather than stage by stage; the PR is the review point.

| Task | Where | Notes |
|---|---|---|
| Reorder, restore, category change | core/data TrackerStore.kt | A move goes to a place among the active items and saves the renumbered list as one transaction |
| Screen content | core/calc EditOptions.kt | Groups (empty categories included), archived items, whether delete is allowed |
| Colour choices | core/calc CategoryColors.CHOICES | Ten pale block fills, each with a hand-picked chart colour for light and dark |
| Screen | composeApp EditOptionsScreen.kt, OptionsController.kt | Full-screen dialog, so the logging sheet stays open behind it |
| Entry points | ActionPickerSheet.kt, DashboardScreen.kt | Right of the "Repeat" button; top right of the Dashboard |

## Decisions made while building
- Actions reorder by dragging a handle. Tapping the handle opens a menu (top, up, down, bottom), so dragging is never required. Categories use the menu only.
- Delete appears only in the Archived list, and only for items with no logged blocks (categories: no actions).
- An action that changes category goes to the end of its new category.
- No schema change: priority, archived and is_leak columns already existed.

## Tests
| Spec | Test |
|---|---|
| CAT-11..16 | core/data EditOptionsTest |
| CAT-17 | No automated UI test; owner's device check |
| CAT-18 | core/db SqlPersistenceTest |
| CAT-19 | core/calc CategoryColorsTest |
| CAT-20 | core/data EditOptionsTest (the Undo button itself: device check) |

107 core tests, 0 failures (JVM).

## UI audit changes (29 Dec 2026)

The owner's screen audit scored 68/100 with 26 findings. Changes that alter earlier decisions:
- The category donut is now a sorted bar list (DASH-03). Labels sit on the bars, so telling categories apart no longer relies on colour.
- Charts and dots use a stronger colour set than block fills. Stored colours are unchanged, so there is no data change.
- Time shows as hours and minutes, and each percentage says what it is a share of.
- The Dashboard opens with time logged and leaks (DASH-08).
- The logging sheet keeps recent actions, the repeat button and "Edit actions" at the bottom (LOG-06).
- Archive can be undone from the message that follows it (CAT-20).
- One set of drawn icons replaces text symbols (ui/Icons.kt).
- Rows reflow at 200% text size instead of squeezing names.
