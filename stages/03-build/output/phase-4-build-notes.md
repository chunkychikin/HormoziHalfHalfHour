# Phase 4 build notes

## 4a: Edit options (29 Dec 2026)

Brought forward at the owner's request after testing on Android. Planned, tested and built as one slice in one PR rather than stage by stage; the PR is the review point.

| Task | Where | Notes |
|---|---|---|
| Reorder, restore, category change | core/data TrackerStore.kt | A move swaps with the nearest active neighbour and saves the renumbered list as one transaction |
| Screen content | core/calc EditOptions.kt | Groups (empty categories included), archived items, whether delete is allowed |
| Colour choices | core/calc CategoryColors.CHOICES | Ten light fills; dark variants are derived as before |
| Screen | composeApp EditOptionsScreen.kt, OptionsController.kt | Full-screen dialog, so the logging sheet stays open behind it |
| Entry points | ActionPickerSheet.kt, DashboardScreen.kt | Right of "Same as previous"; top right of the Dashboard |

## Decisions made while building
- Reordering uses up and down arrows, not dragging. They work one-handed and with screen readers; dragging can be added in Phase 6.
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

101 core tests, 0 failures (JVM).
