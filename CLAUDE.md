# Half Half Hour Tracker

Kotlin Multiplatform app (Android + iOS) for logging your day in 15-minute blocks and reviewing where the time went. It replaces a Google Sheet tracker.

## Folder map
| Path | What it holds |
|---|---|
| CONTEXT.md | Task routing: start here for any request |
| shared/ | Canonical product facts: spec, domain model, maths, architecture, roadmap |
| specs/ | Behaviour specs with test IDs, plus parity fixtures. Tests are written from these |
| _config/ | Stable rules: coding conventions, definition of done |
| stages/ | The per-phase workflow: 01 plan, 02 tests, 03 build, 04 QA gate |
| setup/ | One-time onboarding answers |
| composeApp/, core/, iosApp/ | App source (created in Phase 1; does not exist yet) |

## How to work here
1. Read CONTEXT.md to find the stage.
2. Read only that stage's CONTEXT.md and the inputs it lists.
3. Write handoff notes only to that stage's output/. Stages 02 and 03 also change app source.
4. Stop after writing output and tell the user what to review. Nothing auto-advances.

## Hard rules
- No personal names in code, package IDs or app copy. App name: "Half Half Hour Tracker".
- All dashboard maths lives in core/calc with tests. No calculations in composables.
- Nothing hard-codes 15 minutes, 96 slots or 168 hours.
- App logic never depends on a category or action name; use IDs and flags.
- Do not build anything listed as deferred in shared/product-spec.md.

## Do NOT load
- Other stages' CONTEXT.md files
- Old stage outputs as templates (shared/ and specs/ are authoritative)
- setup/ after onboarding
- Build folders: build/, .gradle/, iosApp/build/

## Naming
lowercase-with-hyphens; stages NN-name; outputs phase-N-[artifact-type].md; spec IDs AREA-NN (e.g. CALC-03)
