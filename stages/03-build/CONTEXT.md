# Stage 03: Build

Job: implement the phase until every test from stage 02 passes, without expanding scope.

## Inputs
| Source | File | Section | Why |
|---|---|---|---|
| L4 | ../01-plan-phase/output/phase-N-plan.md | Tasks | order of work |
| L4 | ../02-write-tests/output/phase-N-tests.md | all | tests to turn green |
| L3 | ../../shared/architecture.md | Modules, Rules | structure |
| L3 | ../../shared/domain-model.md | Rules, Schema | data shapes |
| L3 | ../../shared/dashboard-maths.md | all (calc work only) | formulas |
| L3 | ../../_config/conventions.md | all | code style |

## Process
1. Work task by task; run only the affected tests after each change.
2. Do not change a test to make it pass unless its spec was wrong; note any such change.
3. When all tests pass, run `./gradlew check` once.

## Outputs
| Artifact | Location | Format |
|---|---|---|
| App source | core/*, composeApp, iosApp | Kotlin / Swift |
| phase-N-build-notes.md | output/ | markdown: what changed, test results, deviations |

Then STOP. Tell the user the file path to review. Do not start the next stage.
