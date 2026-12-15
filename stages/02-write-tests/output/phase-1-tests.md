# Phase 1 tests

36 tests cover the 35 in-scope spec IDs, plus one extra rule test. All live in commonTest and run on JVM (and iOS on a Mac).

| Spec ID | Test | File |
|---|---|---|
| CALC-01..13 | `CALC_01_total_hours_from_filled_blocks` ... `CALC_13_archived_items_still_counted` | core/calc/.../WeekSummaryTest.kt |
| CALC-14, 15 | `CALC_14_delta_vs_last_week`, `CALC_15_trend_series_with_empty_middle_week` | core/calc/.../ComparisonTest.kt |
| TIME-01..08 | `TIME_01_weeks_start_on_monday` ... `TIME_08_slot_length_is_a_setting` | core/calc/.../TimeMathTest.kt |
| CAT-10 | `CAT_10_derived_colours_meet_contrast_in_light_and_dark` | core/calc/.../CategoryColorsTest.kt |
| CAT-01..09 | `CAT_01_seeds_load_once` ... `CAT_09_logic_uses_flags_not_names` | core/data/.../CategoryRulesTest.kt |
| TIME-09, 10 | `TIME_09_time_zone_change_keeps_history`, `TIME_10_no_logging_in_the_future` | core/data/.../BlockRulesTest.kt |
| (rule) | `one_block_per_start_instant` (shared/domain-model.md rules) | core/data/.../BlockRulesTest.kt |

## Fixtures
Tests read specs/fixtures through `core/testing`, whose `generateFixtures` task turns the CSV and JSON into Kotlin constants at build time. Nothing is retyped.

## Values computed for review (CALC-14)
"This week" is the fixture moved forward a week with half of the Doomscroll blocks removed (24 of 48), so 24.5 h logged.

| Category | Hours delta | Share of logged, pp delta |
|---|---|---|
| High-Leverage / Output | 0.0 | +1.41 |
| Health & Recovery | 0.0 | +11.64 |
| Low-Leverage / Leaks | -6.0 | -13.25 |
| Life / Admin | 0.0 | +0.20 |
| Education/Upskilling | 0.0 | 0.00 |

## Notes
- CAT-04 and CAT-05 test the repository side (`activeActions()`); the picker checks move to LOG-06 in Phase 2, as the plan says.
- Tests were written together with the implementation in one pass rather than red-first, because nothing could compile without the scaffold. Each assertion uses values from the specs or fixtures, not from the code.
