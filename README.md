# Half Half Hour Tracker

15-minute time tracker that helps you analyse your habits. Kotlin Multiplatform app for Android and iOS (in development).

## Status
Phase 0 (planning) is done. No app code yet. See [shared/roadmap.md](shared/roadmap.md).

## How this repo is organised
The repo uses an Interpretable Context Methodology (ICM) layout so Claude (or any agent) loads only what each step needs:

- `CLAUDE.md`: where am I, rules, what not to load
- `CONTEXT.md`: routes a request to a stage
- `shared/`: canonical product facts (spec, domain model, maths, architecture, roadmap)
- `specs/`: behaviour specs with test IDs and parity fixtures from the original sheet
- `_config/`: coding conventions and definition of done
- `stages/01..04`: plan a phase, write tests, build, QA gate; each stops for review

## Working a phase
Open Claude Code in this folder and say: "run stage 01 for phase 1". Review the output, then ask for stage 02, and so on.
