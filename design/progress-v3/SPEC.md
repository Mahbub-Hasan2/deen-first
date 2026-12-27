# Progress, third version (final)

Chosen by the founder on 27 December 2026: a dashboard on which everything is understood at a glance. It uses the green top, the arch and the sheet of the new Today, Quran and Amal. All rules in `CLAUDE.md` stay. Pictures are 360 x 800 dp, the HTML beside each is the exact source; all numbers in them are examples. `prayer.svg` is a new icon.

## 1. Three tabs

"At a glance" / "এক নজরে" (opens first), "Khatm" / "খতম", "Daily" / "প্রতিদিন". Head and tabs as on the Quran page: while scrolling the tabs stay on solid green. What was on the page before is all still there, spread over these tabs.

**There is no total score.** Prayer, Quran and Amal are never added up or compared, and nothing is compared with other days or people. No streaks, no "missed", no red. Empty days are simply pale.

## 2. One colour for one thing

| | on green | light: strong, ground, empty | dark: strong, ground, empty |
| --- | --- | --- | --- |
| Prayer | `#FFCB62` | `#B4770F` `#FCF4E3` `#EEDDB8` | `#F0B95A` `#2A2413` `#4D4223` |
| Quran | `#74E0B6` | `#0A6B4F` `#EAF4EE` `#CDE3D7` | `#8FD9BC` `#14291F` `#2B4A3B` |
| Amal | `#A9D8F7` | `#2F78A8` `#EAF3F9` `#CBDFEC` | `#86C3EA` `#132632` `#2A4555` |

Only on this page. Colour is never the only sign: every value has its icon and its name.

## 3. At a glance (01 to 04, 10, 11)

- **Today:** three arches in each other, outside Prayer (marked today, of 5), then Quran (goal of today, or today's share of a Khatm plan if there is one), inside Amal (done, of all). Beside them icon, name and number. Paused goals are left out. If prayer marks are switched off, or there is no Amal, that arch and its line are not shown.
- **One sentence**, only about what has happened. The first that fits: the days with Quran in the last 7, if 2 or more; the ayahs of today; the Amal reached today; the prayers marked today; otherwise "Your week begins here" / "আপনার সপ্তাহ এখান থেকে শুরু". Never what is missing.
- **Khatm:** percent, juz done, 30 bars (one for each juz, the present one filled as far as it is read). Below: with a plan what is left today and the end date; without one the ayahs read and "Set a date" / "তারিখ ঠিক করুন".
- **Reading, 7 days:** sum of ayahs and 7 bars. **Prayer, 7 days:** number marked and for each day five dots from Fajr above to Isha below. **Amal, 7 days:** each active Amal with its 7 days, at most 4, then "Show all".
- **Month:** the calendar small, with its dates: all goals, some, nothing written, days to come. The same rules as `CalendarCard` now.
- **Three small ones:** fasting (days marked this month), apps opened with "open anyway" (30 days; not shown if the lock was never on), Hijri date.
- The week always ends with today, which is stronger. Day letters 14 sp.
- Each card opens its details: Khatm and Reading their tabs, Prayer the prayer record, Amal and Month the tab Daily at that place, the small ones their pages.

### What a still picture does not show

- When the tab opens for the first time after the app was started, the three arches fill from below in 900 ms, then bars and dots in 400 ms. Once, not again when coming back. Respect the phone's animator scale.
- A touch on a day in a chart shows that day's numbers in the same card for as long as it is chosen; a touch on the card's head opens the details. Fields at least 24 dp wide with the whole height of the chart as the place to touch; TalkBack reads each day.
- A card grows into the page it opens, if the navigation library that is already used can do it. Otherwise the present transition. No new library.

## 4. Khatm (05 to 07, 12)

- Arch with 30 beads, one for each juz, from the start side; done: golden; begun: a golden core that grows with a ring; others pale. Inside percent and ayahs. Button "Go on" as now. TalkBack: one element, "37 percent, 11 of 30 juz".
- Finished (07): all beads golden, "Khatm complete", the date, the existing words, and "Begin a new Khatm".
- Below first the plan: without one "When would you like to finish?", with one today's share, both dates and all notes that `PlanNotes` shows now, and "Edit".
- 30 juz as fields: done, begun (filled as far as read, with a frame), not begun. A touch opens as now. The number of finished Khatms stays visible if it is more than 0.
- "How it is counted" opens the explanation that stands on the page now. "Start over" with its question as now.

## 5. Daily (08, 09, 13)

- Above the last 7 days as arch-shaped bars with the number of ayahs. A touch on a day shows its date, ayahs, pages and minutes. Today is chosen first.
- Sheet: month calendar with its sheet for a day as now; totals so far (with the milestone sentence); prayer, fasting and Hijri as three tiles; Amal of 7 days with day letters above; reasons for opening apps with quiet bars.

## 6. Other cases

- Letters larger than 1.3: tiles one below the other, the three lines of Today below the arches; charts keep their height and leave out the numbers above the bars if they would touch.
- Arabic: arches, beads and weeks run from the right.
- Everything is calculated from what is stored now. No new storage and no change of any rule or count. Reading may not make the page slow: load 7 and 31 days once.
- Tests: the sentence in all its cases, the three arches with 0, part and more than the goal, paused, prayer off, no Amal, no plan, plan with rest day, Khatm at 0, 1 ayah, finished.

Not drawn: English, Arabic, large letters, landscape.
