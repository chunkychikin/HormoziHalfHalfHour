# Stage 01: Plan phase

Job: turn one roadmap phase into a short, ordered task plan with the spec IDs it must satisfy.

## Inputs
| Source | File | Section | Why |
|---|---|---|---|
| L3 | ../../shared/roadmap.md | the phase's row | scope and exit criteria |
| L3 | ../../shared/product-spec.md | Deferred | what not to build |
| L3 | ../../shared/architecture.md | Modules, Rules | where code goes |
| L3 | ../../specs/README.md | Index | which spec files are in scope |
| L4 | in-scope spec files | all | behaviour to cover |

## Process
1. List the spec IDs in scope for the phase.
2. Break the phase into 5-12 tasks, each naming its module and the spec IDs it satisfies.
3. Flag open questions or spec gaps; do not invent behaviour.
4. Condense into one file.

## Outputs
| Artifact | Location | Format |
|---|---|---|
| phase-N-plan.md | output/ | markdown: scope, tasks, spec IDs, open questions |

Then STOP. Tell the user the file path to review. Do not start the next stage.
