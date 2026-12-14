# Stage 02: Write tests

Job: write failing tests for every spec ID in the approved phase plan, before any implementation.

## Inputs
| Source | File | Section | Why |
|---|---|---|---|
| L4 | ../01-plan-phase/output/phase-N-plan.md | Tasks, spec IDs | what to test |
| L4 | ../../specs/{in-scope files} | the listed IDs | expected behaviour |
| L4 | ../../specs/fixtures/ | files named by the specs | test data |
| L3 | ../../_config/conventions.md | Tests | naming and setup |

## Process
1. For each spec ID, write a test in the module the plan names, named after the ID.
2. Use only public APIs the plan names; add minimal stubs (TODO()) so tests compile.
3. Run the tests; confirm they fail for the right reason.

## Outputs
| Artifact | Location | Format |
|---|---|---|
| Test sources | core/*/src/commonTest, composeApp tests | Kotlin |
| phase-N-tests.md | output/ | markdown: spec ID to test name table, current failures |

Then STOP. Tell the user the file path to review. Do not start the next stage.
