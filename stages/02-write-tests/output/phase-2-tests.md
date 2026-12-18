# Phase 2 tests

37 new tests (73 in total) cover the Phase 2 spec IDs that can be checked without a device. All run on the JVM locally and in CI.

| Spec ID | Test | File |
|---|---|---|
| LOG-01 | `LOG_01_opens_on_current_slot`, `LOG_01_other_day_scrolls_to_top`, `labels_and_scroll_lead` | core/calc/.../LoggingLogicTest.kt |
| LOG-02 | `LOG_02_logged_block_shows_action_and_category`; `LOG_02_log_one_block` | LoggingLogicTest; core/data/.../BlockLoggerTest.kt |
| LOG-03 | `LOG_03_logging_over_a_block_replaces_it`; `replacing_a_block_keeps_one_row` | BlockLoggerTest; core/db/.../SqlPersistenceTest.kt |
| LOG-04 | `LOG_04_range_selects_8_rows_in_either_direction`, `LOG_04_range_skips_future_slots`; `LOG_04_range_fill_logs_8_blocks` | LoggingLogicTest; BlockLoggerTest |
| LOG-05 | `LOG_05_same_as_previous_uses_nearest_logged_row`, `LOG_05_same_as_previous_falls_back_then_null`, `same_as_previous_at_top_of_day_uses_yesterday` | LoggingLogicTest |
| LOG-06 | `LOG_06_picker_order_favourites_recent_categories`, `LOG_06_recent_is_capped_newest_first_and_distinct` | LoggingLogicTest |
| LOG-07 | `LOG_07_search_is_case_insensitive_and_hides_archived`, `archived_category_hides_its_actions_everywhere` | LoggingLogicTest |
| LOG-08 | `LOG_08_clear_drops_total_by_one_slot` | BlockLoggerTest |
| LOG-09 | `LOG_09_week_grid_has_a_row_per_wall_clock_slot`, `week_grid_dst_start_day_has_null_cells_for_skipped_hour`, `week_grid_column_skips_missing_cells` | LoggingLogicTest |
| LOG-10 | `LOG_10_data_survives_restart` (file-backed SQLite, store reopened), `store_writes_through_and_reloads` | SqlPersistenceTest; BlockLoggerTest |
| REM-01..04 | `REM_01_...`, `REM_02_...`, `REM_03_...`, `REM_04_no_repeat_after_reminder_until_next_morning`, `REM_04_new_entry_restarts_gap`, plus DST and custom-window cases | core/calc/.../ReminderPlannerTest.kt |
| REM-05 | Manual: Settings shows "Off" with "Turn on reminders" when notifications are denied | device check |

Device-only checks (owner): tap/long-press/drag feel, notification delivery, dark mode rendering.
