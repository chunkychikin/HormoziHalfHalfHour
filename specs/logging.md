# Logging flows (Phase 2)

| ID | Flow | Given | When | Then |
|---|---|---|---|---|
| LOG-01 | Open on now | app opened at 09:17 | Today screen shows | slot 09:15 highlighted and scrolled into view |
| LOG-02 | Log one block | empty slot 09:00 | tap, pick Work | slot shows Work in its category colour; saved |
| LOG-03 | Replace a block | slot 09:00 = Work | tap, pick Doomscroll | one block at 09:00, now Doomscroll |
| LOG-04 | Range fill | slots 07:00-08:45 empty | long-press 07:00, drag to 08:45, pick Sleep | 8 blocks of Sleep |
| LOG-05 | Same as previous | 08:45 = Walk dog, 09:00 empty | tap "Repeat: Walk dog" on 09:00 | 09:00 = Walk dog |
| LOG-06 | Picker order | favourites Work, recent Doomscroll | open picker | favourites, then categories by priority; recent actions sit at the bottom beside the repeat button and leave out the action it repeats |
| LOG-07 | Picker search | type "do" | search | Doomscroll, Walk dog matched; archived actions hidden |
| LOG-08 | Clear a block | slot has Work | clear | slot empty; totals drop 0.25 h |
| LOG-09 | Week grid edit | week grid of fixture week | tap Mon 09:00, pick Gym | day view and dashboard reflect it |
| LOG-10 | Data survives restart (after SQLDelight) | blocks logged | kill and reopen app | same blocks |
| LOG-11 | Sheet says which time | 09:00 to 10:45 selected | sheet opens | "What were you doing?" with "09:00 to 11:00, 8 blocks" |
