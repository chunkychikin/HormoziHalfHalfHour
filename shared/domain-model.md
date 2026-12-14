# Domain model

Target schema for the SQLDelight step (end of Phase 2). In-memory repositories use the same shapes before then.

## Rules
- Categories and actions are user-defined. Behaviour hangs off flags (is_leak, is_sleep), never names.
- priority orders categories and actions everywhere and breaks ranking ties.
- A block stores local start minute + duration, not a slot index, so slot-length changes never rewrite history.
- start_instant is unique: one block per moment. A new pick replaces the old block.
- Archive, don't delete, anything with history. Delete is allowed only with no blocks.
- Names are unique among non-archived items in the same list, case-insensitive.

## Schema
```sql
CREATE TABLE category (
  id INTEGER PRIMARY KEY, name TEXT NOT NULL, color_hex TEXT NOT NULL, description TEXT,
  is_leak INTEGER NOT NULL DEFAULT 0, priority INTEGER NOT NULL,
  archived INTEGER NOT NULL DEFAULT 0, created_by_user INTEGER NOT NULL DEFAULT 0
);
CREATE TABLE action (
  id INTEGER PRIMARY KEY, name TEXT NOT NULL, category_id INTEGER NOT NULL REFERENCES category(id),
  is_sleep INTEGER NOT NULL DEFAULT 0, is_favourite INTEGER NOT NULL DEFAULT 0,
  priority INTEGER NOT NULL, archived INTEGER NOT NULL DEFAULT 0, created_by_user INTEGER NOT NULL DEFAULT 0
);
CREATE TABLE time_block (
  id INTEGER PRIMARY KEY,
  local_date TEXT NOT NULL,          -- yyyy-MM-dd, day the block starts on
  start_minute INTEGER NOT NULL,     -- minutes after local midnight (wall clock)
  duration_minutes INTEGER NOT NULL,
  start_instant INTEGER NOT NULL,    -- epoch ms; separates the repeated DST hour
  primary_action_id INTEGER NOT NULL REFERENCES action(id),
  note TEXT, updated_at INTEGER NOT NULL,
  UNIQUE (start_instant)
);
CREATE INDEX time_block_date ON time_block(local_date);
CREATE TABLE sleep_rating (wake_date TEXT PRIMARY KEY, quality INTEGER CHECK (quality BETWEEN 1 AND 5), note TEXT);
CREATE TABLE leak_plan (action_id INTEGER PRIMARY KEY REFERENCES action(id), if_then TEXT, weekly_budget_minutes INTEGER);
CREATE TABLE reflection (
  id INTEGER PRIMARY KEY, period TEXT NOT NULL CHECK (period IN ('DAY','WEEK')), period_start TEXT NOT NULL,
  what_worked TEXT, what_leaked TEXT, one_change TEXT, created_at INTEGER NOT NULL,
  UNIQUE (period, period_start)
);
CREATE TABLE setting (key TEXT PRIMARY KEY, value TEXT NOT NULL); -- slot_minutes=15, reminder_gap_hours=4, sleep_window=23:00-07:00
```

## Seed data
| Category | Colour | is_leak | Actions |
|---|---|---|---|
| High-Leverage / Output | #D1FAE5 | 0 | Deep Work, Work, Create sheets, Build / Code, Reading, Sorting info / notes, Logging stats, Planning |
| Health & Recovery | #DBEAFE | 0 | Sleep (is_sleep), Gym / Climbing, Walking/PoGo, Walk dog, Meal / Prep |
| Low-Leverage / Leaks | #FEE2E2 | 1 | Doomscroll, Ps5, Gaming, Idle / Distracted |
| Life / Admin | #FEF3C7 | 0 | Errands / Commute, Social, Partner / Family, Friends, Social events, Networking, Cleaning |
| Education/Upskilling | #CFFAFE | 0 | Leetcode |

Category priority follows table order. Seeded colours are the sheet's light fills; the app derives accessible light and dark variants.
