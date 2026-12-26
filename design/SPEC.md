# Deen First: the new design

The founder approved these screens. They are the target, not inspiration. Build what is drawn; do not design something else, and do not fall back to Material's default look.

Read in this order: `CLAUDE.md` of the repository, this file, `SCREENS.md`. For each screen look at its picture, then take sizes and colours from its HTML file. Where a picture and this file differ, this file wins. Where either would break a rule in `CLAUDE.md`, `CLAUDE.md` wins: stop and ask.

Not compiled: this file was written from the drawings and from reading the code at commit `cbb0777`. No Kotlin here has been built. If the code has moved on, follow the code's structure and keep the look.

## 1. What must not change

- No rule, calculation, data format, permission or dependency. This is a change of appearance and of where things stand. No new library, no image assets of scenery: everything is drawn in Compose.
- No Quran text is edited. **No part of an ayah is ever shown.** An ayah is shown whole or by name and number.
- Only the user marks a prayer. Nothing is ticked because its time has passed.
- `StringParityTest`, `ManifestPrivacyTest`, `ColorContrastTest` and all others stay meaningful and pass. Never weaken a test to make it pass; adapt `ColorContrastTest` only as described in section 4.
- start/end, never left/right. Every text in `values`, `values-bn`, `values-ar`.
- Everything the app can do today stays reachable, also what is not drawn (section 9).

## 2. Colours

| Use | Role | Light | Dark |
| --- | --- | --- | --- |
| Page | `background`, `surface` | `#FFFFFF` (was ivory) | `#0D1B16` |
| Tonal ground: bar, tile, tabs, selected | `surfaceContainerLow` | `#EFF4EC` | `#1B3328` |
| Track of a ring or bar | `surfaceContainerHighest` | `#E1EADC` | `#274235` |
| Hairline | `outlineVariant` | `#E6ECE3` | `#22392E` |
| Text | `onSurface` | `#13251E` | `#E1EBE6` |
| Quiet text | `onSurfaceVariant` | `#51695E` | `#A6BDB2` |
| Action, done | `primary` | `#0A6B4F` | `#8FD9BC` |
| On it | `onPrimary` | `#FFFFFF` | `#082E20` |
| Control edge | `outline` | `#71897E` | `#7E988C` |
| Deep panel, top to bottom | new pair | `#0A4635` to `#0A6B4F` | `#0F4A39` to `#0B3B2E` |
| Light | `Palette.Glow`, `Palette.Gold` | `#FFE7B3`, `#FFB843` | the same |
| Sunrise | `tertiary` | `#7A5420` | `#FFE7B3` |

Gold means light. It is never a button. The gate stays on `#0B3B2E` in both themes. Reader colours do not change.

**Almost no cards.** Lists are rows on the page with a 1 dp hairline between them, not surfaces. A tonal ground is only for something the user acts on or has chosen. `Group` therefore loses its surface and becomes a heading (18 sp, 600) with rows. No shadows.

## 3. Letters, sizes, shapes

Anek Bangla for the interface, the Mushaf font for Arabic, as now. Used sizes: 42 next prayer; 30, 27, 25 titles; 21 page title; 18 heading, 600; 17, 16 rows, 500; 15 text; 14 quiet text. Nothing below 14 sp except the sunrise time (13).

Page edge 20 dp (Today's goals 16). Rows at least 64 dp, touch targets at least 48 dp. Buttons 52 dp, fully round. Icon ground 40 dp, corner 12, icon 22. Panels corner 28, tiles 20, sheets 28 at the top. Tabs: a pill 52 dp high on the tonal ground, the chosen part filled with `primary`.

Use the existing `tight()`, `Space` and components in `ui/components/Components.kt`; change them once instead of styling page by page.

## 4. The living door (`SkyDoor`)

The signature of the app. A new composable used by Today, the prayer times, the Ramadan day and, as a bitmap, the widget. Keep `Door` for progress marks; it already has the right shape.

Coordinates for Today: a canvas 390 wide, centred, 332 high, 1 unit = 1 dp. On wider screens keep the size and centre it.

- Outline: `M96 328C87 328 80 321 80 312V150.8C80 98.4 130.6 77.4 195 46C259.4 77.4 310 98.4 310 150.8V312C310 321 303 328 294 328Z`
- Way of the day: `M80 242V150.8C80 98.4 130.6 77.4 195 46C259.4 77.4 310 98.4 310 150.8V242`. Draw it three times: 11 dp in the page colour (a gap), 3 dp track, 3 dp `#FFB843` up to now.
- Prayers on it: Fajr (80, 242), Dhuhr (113.4, 90.5), Asr (195, 50), Maghrib (276.6, 90.5), Isha (310, 242). Shares of the path's length: 0, .318, .5, .682, 1. Between two prayers the light moves evenly with time. `DayPart.wayOf` uses equal steps, so map its segments to these shares. In Arabic Fajr stands on the right.
- Sun: radius 8, `#FFB843`, 2.5 edge in the page colour, halo radius 15 at 22 %. Only between sunrise and Maghrib. Take its place with `PathMeasure`. Sunrise is a short tick on the way, at its own share, with its time.

Inside the outline, back to front: sky, star pattern, glow, stars, moon, hills, path.

Sky: vertical gradient from y 46 to 304 with stops 0, .52, .86, 1. The horizon is bright, so **no text below stop .85**.

| Part (`DayPart`) | 0 | .52 | .86 | 1 | Glow: colour, centre, radius, strength | Hills back, front | Stars |
| --- | --- | --- | --- | --- | --- | --- | --- |
| DAWN | `#0D2140` | `#1F4563` | `#4B4A69` | `#FFB98A` | `#FF9F73` (195, 306) 72 .55 | `#3A4A63` `#1C3247` | .45 |
| DAY | `#0A4C66` | `#0F6078` | `#18657A` | `#C9EBDD` | `#FFF3C4` at the sun 125 .45 | `#5FA08E` `#1F6B57` | 0 |
| AFTERNOON | `#0A4A3D` | `#17614B` | `#5A6437` | `#FFCB6B` | `#FFCB6B` at the sun 130 .5 | `#8A7A3C` `#1D5440` | 0 |
| DUSK | `#2B1C4C` | `#672B58` | `#8F3C46` | `#FFB45F` | `#FF9A4D` (250, 306) 76 .55 | `#6B2F4A` `#331F3E` | .25 |
| NIGHT | `#061A2C` | `#0A2D3B` | `#12443F` | `#3C8A70` | `#FFF1CC` (195, 92) 90 .22 | `#1B5548` `#0B3029` | .95 |
| no place set | `#0A4F3C` | `#0F664C` | `#1C634C` | `#BFE5CF` | `#FFF3C4` (195, 306) 66 .35 | `#5BA083` `#1A6149` | 0 |

- Pattern: the eight-pointed star in `reference/01-Today.html`, white, 1 dp, 26 % at the top fading to 0 at y 250.
- Hills: `M78 296C112 280 150 288 196 297S276 281 312 290V332H78Z` and `M78 312C124 296 168 304 214 309S284 298 312 303V332H78Z`. No mosque silhouette, no lanterns.
- Path of light, `#FFD98A`: `M207 306.5C214 312 184 315 178 321C176 324 172 328 168 332H232C226 328 212 325 210 321C209 316 220 312 211 306.7Z`. Alpha `.15 + .85 * share`.
- Moon: centre (195, 92), radius 11.5, `#FFF1CC`, faint marks, halo radius 20 at 14 %. Its shape follows the shown Hijri day d: lit share `(1 - cos(2 * PI * d / 29.53)) / 2`, waxing before day 15, waning after. It is a drawing, not a sighting: no words about it, no content description.
- Light on the page below the door: `M96 322H294L346 384H44Z`, `#FFCF73` (dark `#C99B45`) fading to 0 from y 324 to 384, soft edges. Use gradients; `BlurEffect` needs API 31 and minSdk is 26. Alpha `.18 + .82 * share` (dark `.18 + .5 * share`).

`share` = finished goals of today / goals of today, the number that Today already counts. It shows the user's own list, never the worth of worship.

`ColorContrastTest`: replace the two sky tests. For every part and the "no place" sky, white (with `PASSED_ALPHA` where used) must reach 4.5 on the gradient from y 122 to 232, and `Palette.Glow` from y 238 to 262, both with the glow drawn over it for x 115 to 275. The table above was measured this way; the lowest value is 4.6.

Motion, once when the screen is first seen (`rememberSaveable`): the way is drawn in 1300 ms; hills rise 26 dp in 1000 ms; rings fill in 1000 ms after 500; the light on the page appears after 700 ms; the sun fades in at 1100 ms. After that only changes of `share` move, 600 ms. Nothing loops. Respect the phone's animator scale. Draw with `drawWithCache`; a new minute may not rebuild gradients.

When letters are larger than 1.3 or the screen is lower than 700 dp, do what `Sky` does now: leave the marks around the door out and show the times below, so that nothing overlaps.

## 5. Today (01 to 07, 57, 63, 64)

Top to bottom: greeting with both dates and two icons on the page itself (no coloured band, so dark status bar icons in the light theme; remove `DarkTop()` here) · door · place and method · goals · one action · Deen Focus · Ramadan · more.

- In the door: "next prayer", its name 42 sp, its time 19, time left 18 in Glow. A tap opens the prayer times. Without a place: one white button.
- Marks around the door, 34 dp in a target of 100 x 56: if `salahOnToday` is on, an empty ring, or a filled one with a tick **only if the user recorded it**; a tap opens the sheet in 07 (the existing marking code). The prayer whose time it is has a thicker ring and a bold name. If it is off, show small dots without ticks and let the tap open the prayer times.
- `method` line: keep it. It says that the times are calculated.
- Goals: rings of 64 dp, four in a row, more rows if needed: Quran, Khatm plan, make-ups, Amal in the user's order. In the ring the icon, or a tick when done; below the name and the count. A lock mark only where `lockActive` and the lock's list ask for it, as now. Paused and resting goals are shown quiet and do not count, as now.
- A tap on a ring chooses it. The bar below shows the chosen goal and its one action, with a small pointer to the ring. First choice: the first open goal, goals of the lock before others. The action is the existing one: read, open the plan, +1, done.
- What `QuranCompanion` and `CountLine` offer beside that (change the goal, "read elsewhere", pause, open the counter) moves behind a long press on the ring and a "more" button in the bar. Nothing may get lost.
- All done: title "আজকের সব লক্ষ্য পূরণ", at the end "আলহামদুলিল্লাহ". No confetti.
- `WelcomeBackCard`, `PendingCard`, `UnusualChoice` and `AdhkarPreview` stay with their conditions, as plain rows or one tonal ground between the door and the goals; adhkar below Deen Focus. While Ramadan lasts, its two times stand directly below the door. (Changed on 26 December 2026 at the owner's wish for a calmer page: no `AdhkarPreview`; the duas are the first shortcut below.)
- "More": four tools and "see all", which opens 48.

## 6. Quran (13 to 23, 58)

- The hero is the Mushaf, open at the reader's page: two **whole** pages from `MushafPage`, laid out at 340 dp and scaled to 155 dp each. Odd page on the right, even page on the left, also in Arabic. A page is never cropped and a line never leaves it; check pages 1, 2, 50, 94, 187, 604. The lines that hold the current ayah have a `#FFE9B8` ground. Paper, spine shadow, page edges and the ribbon: `reference/13-Quran.html`. The ribbon hangs below the book, never over the text. For screen readers it is one element: "Open Quran, pages 93 and 94, your place is ayah 100". Draw it into a bitmap off the main thread and keep it until the page changes.
- Below: "read from here", then today's amount and 30 bars for the 30 parts, then recently opened, familiar suras, daily recitation. Search is an icon in the title of all four tabs. The part with favourites leaves this page; it has its own tab.
- **Fix:** `opening()` in `QuranHomeScreen.kt` cuts ayahs after 16 letters, which changes their meaning (2:255 becomes "there is no god ..."). Remove it and all five uses: `DuaScreen.kt:89`, `QuranHomeScreen.kt:134` and `:149`, `LibraryTab.kt:207`, `ReaderScreen.kt:270`. In its place: the name if it has one, sura, ayah number, page, and the whole Arabic name of the sura. Add a test that no function shortens Quran text.
- Suras: a search field, and the sura being read framed with "you are at ayah n". Juz: 30 doors in five columns, light = share read in the Khatm; a tap chooses a part and the panel above shows its beginning and opens it. Favourites as drawn; a tap opens the whole ayah (21).
- `WhereSheet`, `GoToSheet`, arranging, the picker and the history switch keep working.
- Reader: same functions; only the head and the foot as drawn.

## 7. Deen Focus (35 to 47, 62)

No rule changes. `FocusState` decides what is shown; the texts must stay true for every state.

- One picture explains it everywhere: goals on a line, the door, the apps.
- `OFF` and never set up: 35, then three steps 36, 37, 38, then 39. Coming back later opens the first step that is missing. `NO_APPS` and `NO_ACCESS`: 42 with the list of steps. `OPEN`: 40. `DONE`: 41. `NO_GOALS`: 40 with the existing sentence instead of the line of goals. Switched off after set-up: 40 with the switch off and "no app is held back".
- 38: one permission at a time, the next only when the first is given; `rememberOnResume` checks after coming back from the settings. The reliable mode is shown only where `reliableModeExists`; its explanation stays. The battery part follows below as optional.
- 37: the phone's own app icons and names. The coloured icons in the drawing are placeholders. Messaging apps stay in their own part with the warning. Phone, SMS, settings, launcher and emergency are not listed.
- 40: the headline says what is missing in one sentence ("ইস্তিগফার হলেই অ্যাপ খুলবে"); with more than one open goal: "আর n টি লক্ষ্য হলে অ্যাপ খুলবে". The button goes to the next goal.
- `PendingCard` stays directly below the hero of 40, 41 and 44. It is not drawn. So does `lock_limits_text` at the end of 44.
- 43: modes with what they do in words, emergency unlocks, and `LoosenDelay`. "মধ্যম: দিনে ২ বার" comes from `BALANCED_OPENS`.
- 44: focus at prayer times, focus times, pause, daily limits, each with one sentence. If a rule needs a place or usage access, say so there, as now.
- 45: the app's name and icon, the next open goal large in the door, one filled button for it, other goals as rows. Below: home, and exactly what `LockRules.options` allows, including the waiting seconds, the count left, the emergency dialog, "used up" and "make-up first". `ReasonPicker` and `NextAyah` (whole ayahs only) stay, below the button. Other holds (`FOCUS`, `PRAYER`, `LIMIT`) keep their sentence, the door without a goal in it, and no light. 47: the light fills the door during the five seconds.

## 8. The rest

- 08, 61: the timetable stands in the large door. The next prayer is on a Glow ground. "What it is based on" keeps every line that is there now. No text below stop .85 of the sky.
- 34: while the fast lasts, the door shows the time left until iftar, or until suhoor ends.
- 11: facing the Qibla, the ring fills and the words change; never say it is exact; the accuracy line stays.
- 12: the widget is `RemoteViews`: draw the ground into a bitmap for its size, keep the texts as `TextView`s. Update as now, at the next prayer, at midnight and when a goal changes; no new alarms. Three sizes only if it stays one provider with size-dependent layouts (API 31) and today's layout below that.
- 24 to 33, 48 to 56: as drawn, with the shared components.
- **App icon** (decided after these drawings): where the app shows itself, use `AppMark`, not a door. That is the head of "About" (56), the first page of the welcome (52) and the row that shows what to look for in the phone's settings (38). Files: `docs/brand/`.

## 9. Not drawn, but it stays

`CompareScreen`, `PrayerSettingsScreen`, `DataSection` with backup, password and delete, privacy, licences, `QuranGoalEditor`, `GoToSheet`, `RangeSheet`, all dialogs, empty and error states, `UnusualChoice`, `ReasonsCard`, `OtherClockNote`, tablets and landscape. Give them the new colours, rows and buttons, and change nothing else.

Texts: reuse a string whose words are the same. For new ones take the Bengali from the drawing, write plain English and Arabic, and list every new Arabic text in the pull request for the founder to have checked. Do not write religious text.

## 10. How it is checked

For every phase: `./gradlew assembleFdroidDebug testFdroidDebugUnitTest lintFdroidDebug`, and the same for `Play`. Then compare each changed screen with its picture side by side, on a device or emulator if there is one: light and dark, Bengali, English and Arabic, letters at 100 % and 200 %, a 360 dp wide phone. If there is no device, say so plainly and do not claim that it looks right.
