# Coding conventions

## Kotlin
- Kotlin official style. Explicit types on public API. No `!!` in shared code.
- Immutable data classes in core/model. IDs are value classes (CategoryId, ActionId).
- Dates: kotlinx-datetime only. Never add 24 h to move a day; use LocalDate arithmetic and the TimeZone.
- Durations in minutes (Int) in storage; convert to hours only for display.

## Tests
- Every spec ID in specs/ maps to at least one test named after it: `CALC_01 total hours from filled blocks`.
- core/calc tests run in commonTest (kotlin.test). Fix "now" with a test Clock and Australia/Sydney unless the spec says otherwise.
- Fixtures live in specs/fixtures/ and are copied into test resources, not retyped.

## UI
- Compose Multiplatform, Material 3, light and dark themes.
- Category colours: derive fills that meet WCAG AA (4.5:1) against their text in both themes.
- Touch targets at least 48 dp; primary actions reachable one-handed (bottom of the screen).

## Git
- Branch per phase or feature; PRs into main. Conventional, short commit messages.
