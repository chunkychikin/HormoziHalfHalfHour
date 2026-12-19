# Phase 3 tests

17 new tests (90 in total), all in commonTest or jvmTest and run in CI.

| Spec ID | Test | File |
|---|---|---|
| DASH-01 | `DASH_01_weeks_newest_first_from_first_logged_week` | core/calc/.../DashboardTest.kt |
| DASH-02 | `DASH_02_headline_figures_format_like_the_sheet` (30.5 h, 18.2%, 137.5 h, Health & Recovery, Doomscroll) | DashboardTest |
| DASH-03 | `DASH_03_donut_has_4_slices_and_zero_category_only_in_legend` | DashboardTest |
| DASH-04 | `DASH_04_seven_bars_monday_tallest` (21.75 h, 8.75 h) | DashboardTest |
| DASH-05 | `DASH_05_deltas_formatted_with_sign` (Leaks −6 h, −13.2 pp) | DashboardTest |
| DASH-06 | `DASH_06_trend_has_a_line_per_category_over_all_weeks` | DashboardTest |
| DASH-07 | `DASH_07_chart_colours_stand_out_in_both_themes` (3:1, SC 1.4.11); text colours already covered by CAT-10 | DashboardTest |
| SLEEP-01 | `SLEEP_01_night_hours_exclude_naps` (14 Dec = 5.25 h, 2 naps) | core/calc/.../SleepStatsTest.kt |
| SLEEP-02 | `SLEEP_02_run_across_midnight_belongs_to_wake_date` | SleepStatsTest |
| SLEEP-03 | `SLEEP_03_bed_and_wake_from_longest_run` | SleepStatsTest |
| SLEEP-04 | `SLEEP_04_consistency_uses_anchor_offsets_across_midnight` (23:40, 37 min, same for any anchor), `SLEEP_04_average_can_land_after_midnight` | SleepStatsTest |
| SLEEP-05 | `SLEEP_05_one_night_shows_dash` | SleepStatsTest |
| SLEEP-06 | `SLEEP_06_unrated_nights_skip_quality_average_but_count_hours`; `SLEEP_06_rating_is_optional_and_reloads`; LOG-10 test now also checks a rating survives restart | SleepStatsTest; core/data BlockLoggerTest.kt; core/db SqlPersistenceTest |

Note: the Phase 1 tests doc lists the Leaks pp delta as −13.25; the exact value is −13.2486, so one decimal is −13.2.
