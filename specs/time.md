# Time, weeks and DST (core/calc)

| ID | Rule | Given | When | Then |
|---|---|---|---|---|
| TIME-01 | Weeks run Monday to Sunday by local date | date Wed 16 Dec 2026 | weekOf | starts Mon 14 Dec 2026 |
| TIME-02 | Normal day slots | 15-min slots, 15 Dec 2026 | slotsFor(day) | 96 slots, first 00:00, last 23:45 |
| TIME-03 | DST start day has fewer slots | Sun 4 Oct 2026, Sydney (02:00 jumps to 03:00) | slotsFor(day) | 92 slots; no slot starts 02:00-02:45 |
| TIME-04 | DST end day has more slots | Sun 5 Apr 2026, Sydney (03:00 falls back to 02:00) | slotsFor(day) | 100 slots; 02:00-02:45 appears twice with different instants |
| TIME-05 | Week length follows DST | weeks of 28 Sep 2026 and 30 Mar 2026 | weekHours | 167 and 169 |
| TIME-06 | Midnight block | block 23:45-00:00 on Sun 20 Dec | assign | day 20 Dec, week of 14 Dec |
| TIME-07 | Current slot | now 09:17 | currentSlot | slot starting 09:15 |
| TIME-08 | Slot length is a setting | 30-min slots | slotsFor(15 Dec) | 48 slots |
| TIME-09 | Time zone change keeps history | block logged 09:00 Sydney; device moves to Europe/London | read back | still 15 Dec 09:00 local, same instant |
| TIME-10 | No logging in the future | now 09:17 | log slot 09:30 | rejected |
