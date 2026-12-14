# Definition of done (per phase)

A phase is done when the stage 04 report shows:
1. Every spec ID in scope for the phase has a passing test (list them).
2. `./gradlew check` passes; Android app builds and launches; iOS app builds and launches on a simulator.
3. No deferred feature from shared/product-spec.md was built.
4. No hard-coded 15, 96 or 168 in core/calc or UI (grep).
5. The report lists: done, not done, how to run on both platforms, tests that pass.
