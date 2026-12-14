# Phase 0 QA report (15 Dec 2026)

**Verdict: PASS WITH NOTES.** Planning and workspace items are complete; build and test checks are not applicable because no Gradle project exists yet.

## Acceptance items
| Item | Result | Evidence |
|---|---|---|
| Data model and dashboard maths summarised | Pass | Plan doc "How the sheet works today", "Sheet audit"; shared/dashboard-maths.md |
| Module layout | Pass | shared/architecture.md (6 modules, dependency rules) |
| DB schema | Pass | shared/domain-model.md (target schema, rules, seeds) |
| Screen list | Pass | Plan doc "Screen list" |
| Open questions answered | Pass | shared/product-spec.md Decisions; plan doc Decisions |
| Edge cases captured as specs | Pass | 72 spec IDs across specs/*.md, DST/Sydney in TIME-03..05, midnight TIME-06 |
| Parity fixtures | Pass | Recomputed specs/fixtures/week-2026-12-14-blocks.csv with the seed mapping: all 33 checks in week-2026-12-14-expected.json match (blocks, totals, %, unlogged, category x day, top category, top 10 order) |
| ICM structure | Pass | L0/L1 files, 4 stage contracts with Inputs/Process/Outputs and STOP, no forward references, all referenced paths exist, ~6.7k tokens total |
| Deferred scope not specified | Pass | Secondary tags, CSV import/export, 30-min reminders appear only in the Deferred list |

## Build and tests
Not applicable: no Gradle project. First build is a Phase 1 exit criterion.

## Notes (by severity)
1. **Medium: CAT-04 and CAT-05 mention the picker UI but the roadmap puts all CAT specs in Phase 1.** Phase 1 should test these at repository level and leave the picker parts to Phase 2/4.
2. **Medium: iOS build needs a Mac with Xcode.** Not yet confirmed installed; Phase 1's exit criterion depends on it.
3. **Low: stage 04 updates shared/roadmap.md**, outside its own output/. Accepted as the one place phase status lives.
4. **Low: specs/reminders.md marks the 23:00-07:00 sleep window as an assumption.** The owner confirmed it on 15 Dec; update the wording.

## Must fix before Phase 1
None blocking. Note 1 is handled in the Phase 1 plan; note 4 is a wording update.
