# Stage 04: QA gate

Job: check the finished phase against its scope and the definition of done, and write the phase report for the owner.

## Inputs
| Source | File | Section | Why |
|---|---|---|---|
| L4 | ../01-plan-phase/output/phase-N-plan.md | Scope, spec IDs | what was promised |
| L4 | ../03-build/output/phase-N-build-notes.md | all | what was done |
| L3 | ../../_config/definition-of-done.md | all | pass criteria |
| L3 | ../../shared/product-spec.md | Deferred | scope creep check |

## Process
1. Use the phase-qa-gate skill if available; otherwise follow these steps.
2. Run `./gradlew check`; build and launch Android and iOS.
3. Tick each definition-of-done item with evidence (command output, file path).
4. Update the phase's Status in shared/roadmap.md to "Done, awaiting approval".

## Outputs
| Artifact | Location | Format |
|---|---|---|
| phase-N-report.md | output/ | markdown: done, not done, how to run on both platforms, passing tests |

Then STOP. The owner approves before the next phase starts.
