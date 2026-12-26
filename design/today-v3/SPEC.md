# Today, third version (final)

Chosen by the founder on 26 December 2026. It replaces every earlier draft in this folder and sections 4 and 5 of `design/SPEC.md` for the page Today. All rules in `CLAUDE.md` stay.

Pictures are 360 x 800 dp. The HTML beside each picture is the exact source: take sizes, colours and paths from there. `icons/` holds the new icons as SVG.

| Picture | Shows |
| --- | --- |
| 01, 02 | night, two goals; scrolled to the end |
| 03 to 06 | dawn, day, afternoon, dusk |
| 07, 08 | dark theme |
| 09 | one goal |
| 10 | six goals, app lock on |

## 1. The sky

- It fills the top of the page from edge to edge, also behind the status bar (light status bar icons in both themes). 438 dp high at 360 dp; the white sheet with corners of 26 dp lies 26 dp over it. In the dark theme the sheet is `#0D1B16`.
- It scrolls with the page. When the sheet reaches the status bar, the bar gets the ground of the sheet and icons that can be read on it.
- Head: greeting (18 sp, 600) and both dates (14 sp), at the end Qibla and settings, 48 dp each. The Hijri year may be left out here; TalkBack says it.
- The arch is a thin line of light with two fainter ones around it. Inside: sun or moon, "Next prayer", its name (46 sp, 600), its time, the time left in `#FFE7B3`.
- When the next prayer is on the next day the small line says "Next prayer, tomorrow" / "পরের নামাজ, আগামীকাল".
- Sun by day and in the afternoon, moon at night, dawn and dusk. The moon follows the shown Hijri day d as `design/SPEC.md` section 4 says (lit share `(1 - cos(2 * PI * d / 29.53)) / 2`, waxing before day 15). The pictures show day 17. It is a drawing, not a sighting: no words about it and no content description.
- Colours per `DayPart` (gradient stops 0, .42, .84, 1):

| Part | Sky | Inside the arch, top and bottom | Hills | Glow |
| --- | --- | --- | --- | --- |
| DAWN | `#0B1B38` `#1A3A58` `#3F4F72` `#D98F78` | `#38597B` `#E9A78A` | `#22364A` `#122433` | `#FFB08F` .22 |
| DAY | `#063A52` `#0A4C63` `#125A6B` `#6FB0A8` | `#125F74` `#8CC8BE` | `#1B5A50` `#0C3A35` | `#D8F2E4` .08 |
| AFTERNOON | `#06382F` `#0B4E3F` `#245B43` `#8E7A3F` | `#1F6A50` `#D9A74E` | `#14493A` `#083228` | `#FFD98A` .20 |
| DUSK | `#1D1538` `#46244F` `#6E3450` `#D98552` | `#6A3558` `#F0A062` | `#3A2340` `#221629` | `#FFA665` .24 |
| NIGHT | `#030F1B` `#07222F` `#0D3C3E` `#1F6A5A` | `#1C5A5E` `#3E9A83` | `#0D3B35` `#072A26` | `#9FE3C8` .28 |
| no place set | `#063A2D` `#0A5240` `#14644D` `#5FA98B` | `#1A6B53` `#8CCBB0` | `#114A3B` `#083228` | `#BFE5CF` .16 |

- `ColorContrastTest` measures every text on the sky where it stands, for every part, with glow: at least 4.5. Adapt the place of measuring to this page, never the limit.
- Without a place: the existing words and the way to set a place stand in the arch, and the row of prayers is left out.
- The old door with the way around it, the hills with the path of light and the light below the door leave this page. Remove what nothing else uses. Prayer times, Ramadan day, widget and app icon keep theirs.

## 2. The five prayers

- One row on the dark hills: name, mark, time. In Arabic Fajr stands on the right. A field is a fifth of the width and at least 48 dp high.
- Marks: marked as prayed: filled `#FFE7B3` with a tick. Prayed late: the same tick, not filled. The prayer whose time it is: thick ring with a dot, name in `#FFE7B3`; when it is already marked, the filled tick and the coloured name. Passed and not marked: thin ring in `#FFE7B3`. Still to come: thin grey ring. The difference between the last two only shows what can be touched: no word, no colour of warning. TalkBack says what it says now.
- A touch marks as now, a long press opens the sheet as now. With `salahOnToday` off: dots without ticks, and a touch opens the prayer times.
- The golden line runs evenly with time between two prayers. It is time, not merit.
- Below: "Doha, calculated times", which opens the prayer times. While Fajr's time is running it begins with the sunrise: "Sunrise 6:17, Doha, calculated times", because then Fajr ends.
- During Ramadan the panel with its two times stands first on the sheet, as it stands below the door now.

## 3. Goals of today: one card

- Heading (20 sp, 600), beside it quietly "0 of 2", at the end "+ Add", which opens the same page as adding an Amal now.
- One card, `surfaceContainerLow`, corner 24, padding 6. Above the goals, below the one action of the chosen goal. No pointer any more.
- 1 goal: one line with ring, name, count and button. 2 goals: two equal fields, ring beside the words. 3 or 4: equal columns, ring above the words. 5 and more: fields of 68 dp in one line that scrolls sideways, the next one partly seen; the chosen one is scrolled into sight.
- The chosen goal has a white field (dark: `#23402F`), corner 18. A touch on another goal chooses it; the field moves in 200 ms, or at once when animations are off. A reached goal is a filled circle with a tick.
- The three dots are gone. A touch on the words beside the button opens the sheet with everything else (`GoalMore`); a long press on a goal does it too. TalkBack names this action. Nothing that can be done today may get lost.
- A counter with a target over 10: the button says "Count" / "গুনি" and opens the counter page; "+1" is then in its sheet. Up to 10 it stays "+1".
- The lock mark stays on the goals the lock asks for, as now. Paused and resting goals stay quiet, as now. All done: the existing calm sentence.
- Counting, `firstChoice`, the user's order and the lock rules do not change.

## 4. App lock and Ramadan: two equal tiles

- Both 118 dp high or more, corner 22, 12 dp apart. If only one is shown, it takes the whole width. With letters larger than 1.3 they stand one below the other.
- **App lock.** The founder did not recognise it under the name "Deen Focus", so here it is called App lock / অ্যাপ লক. Its page keeps "Deen Focus (app lock)". The tile is always there; the cross and `focusHintClosed` go.

| `FocusState` | At the end, above | Below the name |
| --- | --- | --- |
| `OFF` | Set up / চালু করুন | Goals first, then apps / আগে লক্ষ্য, পরে অ্যাপ |
| `NO_APPS`, `NO_ACCESS`, `NO_GOALS` | Finish / শেষ করুন | Not working yet / এখনো কাজ করছে না |
| `OPEN` | On / চালু আছে, lock white on `primary` | 6 apps wait / ৬টি অ্যাপ অপেক্ষায় |
| `DONE` | On / চালু আছে, lock white on `primary` | Goals done / লক্ষ্য পূরণ হয়েছে |

- It never says "on" while nothing could be held back, and never that all apps are open, because times and limits may still apply.
- **Ramadan.** Shown from 60 days before the expected first day (now 10), every year, by the user's own calendar with his corrections; on 26 December 2026 that is 44 days. Still shown on the 1st and 2nd of Shawwal, gone on the 3rd: `TOLD` becomes 2 and its test changes with this decision. Tests: 61 and 60 days before, last day, 1st, 2nd and 3rd of Shawwal, and a second year.
- The word "Expected" / "সম্ভাব্য" always stays with the date. One day before and after the end, the existing words are used. During Ramadan the tile is not shown, because the panel is above.

## 5. Shortcuts, navigation, icons

- Four shortcuts with one word each: Duas, Tasbih, Calendar, More / দোয়া, তাসবিহ, ক্যালেন্ডার, আরও. TalkBack keeps the full names.
- Navigation on all four tabs: 68 dp, a hairline above, icons of 26 dp. Closed: line, `onSurfaceVariant`. Open: filled, `primary`, name 600. Filled forms: `today_filled.svg`; the book filled with a line in the page colour; the circle filled with a tick in the page colour; the three bars filled.
- All icons have a 24 grid, a line of 1.7 and round ends. Draw them as vector drawables from `icons/` and use them wherever the same thing is meant in the app. The book is for the Quran only.

## 6. Other cases

- Letters larger than 1.3: the sky grows with its text, the marks stand as a list below the arch if five columns do not fit, the button of the card stands below its words.
- Landscape and tablets: the sky is full width, its content and the sheet at most `Space.maxWidth`, centred. In landscape the sky is as high as its text needs.
- Motion once, when Today is first seen: the line of light is drawn in 900 ms, the golden line in 900 ms, rings fill in 800 ms. Nothing loops. Respect the phone's animator scale. A new minute may not rebuild gradients.
- Light and dark keep the same skies.

## Checked when drawing

Contrast on the sky measured in the pictures for all five parts, lowest value 4.5 or more. Not drawn: Arabic, large letters, landscape, no place, paused goals.
