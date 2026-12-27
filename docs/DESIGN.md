# Design system

The tokens and components in short: [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md). Why it looks as it does: [PREMIUM_DESIGN_DIRECTION.md](PREMIUM_DESIGN_DIRECTION.md).

Deen First puts the user's own Quran and Amal goals for the day before the apps they chose. The design has one job: to make that order clear, and then to get out of the way.

## The door

The picture inside the app is a door with a pointed arch (`ui/components/Door.kt`). Light rises in it as the goals of the day are done. It appears where the order matters: on the pages of the prayer times and of Ramadan, on the lock screen and in Deen Focus. Where the app shows itself, its icon stands and not a door: on About, on the first page of the welcome and beside the app's name in the steps for Android's settings (`AppMark`).

- It shows how far the user's own list is. It never measures worship, and no text may suggest that it does.
- It is a shape, not calligraphy. Quran text is never used as decoration.

## Today

The first screen is a companion for the day, not a dashboard. It answers in this order: when is the next prayer, what comes before my apps, and what is left of today's goals. What else the app can do stands at the end. The parts are listed in [HOME_DASHBOARD_REDESIGN.md](HOME_DASHBOARD_REDESIGN.md).

- **The sky** (`ui/today/TodaySky.kt`, drawn by `SkyArt.kt`) fills the width up to the top of the phone and has the colours of the hour, from the calculated prayer times. In the arch stand the next prayer, its time and the time left. The drawing is built once for a part of the day; a new minute only writes the words again. While the page moves, its topmost colour lies behind the phone's clock and fades out just below; at rest it is not there.
- **The five prayers** (`PrayerRow.kt`) stand below the horizon, joined by a line that is golden up to the present. That is about the clock. The marks are about the user's own notes, and only about them: an empty ring means that nothing is noted, never that a prayer was missed. The first touch notes "prayed", a second touch or a long press opens the sheet. Whoever does not note prayers sees small dots. Between midnight and Fajr the times and marks are those of the evening before, and a line says so. With large letters they are a list. Between midnight and Fajr the marks are those of yesterday: the line with the place begins with it, and TalkBack says it with every prayer. The whole sentence stands on the page of the prayers.
- **The goals** (`TodayGoals.kt`, places in `GoalPlaces.kt`, design/today-goals) are fields that open or mark with one touch. The first open one is large, those that the lock asks for before others; then come the open, the resting or paused and the reached ones. The order is kept from the moment Today is opened or come back to. The three dots and a long press open everything else about a goal and never the goal itself. With large letters fewer stand beside each other. Tested in `TodayGoalsTest` and `GoalTouchTest`.
- **App lock and Ramadan** (`TodayTiles.kt`) are two equal tiles. The lock says what it does at this moment (`LockWords`) and is never called on while nothing could be held back. Ramadan is there from sixty days before it and on the first two days of Shawwal, by the user's own calendar; its date never stands without "expected". While it lasts, its times stand first on the sheet.
- **When a goal is reached** its ring closes with a tick, and the words beside the title name it for six seconds, also to TalkBack. With all goals done the title says so, and beside it stands "Alhamdulillah". No points, no confetti.
- Paused goals and rest days are quiet and do not count.
- The page of Deen Focus and the lock screen explain it with one picture: goals on a line, the door, the apps behind it (`ui/lock/`). In these doors the light means how much of the goals is done, or how much of the short pause has passed. The lock screen stays on Deep in both themes.
- A small lock at a ring or beside a name means that the lock asks for this goal. It is shown only while the lock works.

## Icon and opening

The app icon is a D whose first stroke is lit, on deep green. The files, the sizes and the rules are in [brand/](brand/). Gold is kept for light and is used nowhere as a button.

- Opening the app from its icon shows the same mark on the dark ground; the lit stroke opens and Today appears through it (`ui/components/Opening.kt`). It takes under a second, waits for nothing else, and does not come after a notification or the lock screen.
- When Today is first seen, the line of light in the arch and the golden line of the prayers are drawn once and the rings fill. Nothing else moves by itself, and nothing moves when the phone's animations are off.
- `ic_splash.xml` and `Opening.kt` must keep the same size and place of the stroke.

## Settings

Built after `design/settings-v3/`. The whole page fits one screen of 360 x 800 dp: the green card of the app lock, then white cards on a quiet ground. Every row says what it is set to now.

- **The lock** (`LockPanel`, `domain/FocusState.kt` `LockCard`): on, off, or not working yet with the reason. There is no switch on the page; the card opens the page of the lock.
- The theme is chosen in place, the language in a sheet (`ChoiceSheet`, the same everywhere). The switch of the holiday news turns by itself; the words beside it open what is read, from where and when.
- **Backup and data** (`DataSection.kt`): save, restore, privacy, and at the end "Delete all data" with its question.
- **The pages behind it** stand on the same ground: `CardScreen` instead of `SubScreen`. Inside it `Group`, the rows and the icons take the look of the cards by themselves (`Cards.kt`, `LocalCards`); `PageCard` is a card without a title. Sheets above it keep the look of all sheets.

`design/settings-share/` adds the switch for the adhan, telling friends and the website. `rememberAdhanSwitch` is the one switch for the adhan: every place that shows it uses it, so that they cannot disagree. When Fajr may sound on a silent phone stands in `AdhanMoment`. The end of the page is one tinted field for telling friends and three fields of 78 dp; with letters larger than 1.3 all four are lines of a card.

## Icons, sizes and spacing

- An icon before a name is always an `IconMark`: 22 dp in Emerald on a 40 dp sage ground, on every screen. No icon has a colour of its own.
- Buttons are at least 52 dp high, everything else that can be tapped at least 48 dp. Rows lie directly on the page with a hairline between them. Panels have 28 dp corners, tiles 20 dp; there are 24 dp between two groups.
- `+` is only for adding and counting on, a tick only for something done or chosen.

## Reading the Quran

Nothing may stand between the reader and the text.

- The page has a warm paper colour, dark ink and Emerald for the ayah signs and sura panels. No cards, no shadows, no lines around the page.
- "Only the Quran" shows the lines of the printed page; "With translation" shows ayah by ayah. The place is kept when changing between them.
- The name at the top opens "go to": page, sura and ayah, juz, favorites. So does the line at the foot, which says how far today's reading is.
- With translation, a touch on an ayah opens everything that can be done with it; the bookmark at the top lists the ayahs of the open page. No signs stand beside the text, only a bookmark at an ayah that is kept.
- On the printed page the choice between the two views stands first in the reading settings, because the page needs the height.
- Pages are turned by the finger, from right to left as in the printed book, or with the two buttons. Sliding is usual; folding, fading and one long page can be chosen.

## The Quran tab

- **The green top** (`QuranGreen.kt`, design/quran-v3) fills the width up to the top of the phone and is the same at every hour; the sky belongs to Today. Head and tabs lie over all four pages. While a page is scrolled the head goes away and the tabs stay on a solid green below the phone's clock; the page ends at the lower edge of that green. Everything there is only moved: the green, the arch and the Mushaf are built once.
- **The open book** stands in the arch of Today (`Arch.kt`, `QuranHero.kt`, `OpenBook.kt`): the two printed pages at the place of the main reading, whole, with exactly the words and lines of the reader. The odd page is on the right in every language. The lines with the reader's ayah have a light ground. It is one picture, drawn beside the main thread and kept; a screen reader hears one sentence and not 200 words. A visit from the shelf, such as Al-Mulk in the evening, never moves it. The name above it is at most 84 dp wide, so that it never touches the line of the arch.
- **Today and the Khatm** stand in one card on the sheet: today's amount, and one bar for each of the 30 parts. On the first day it shows nothing read, and the button says "Start reading".
- **Recently opened** shows three suras at most, each once with its latest place. The history keeps every place.
- **Common surahs** are tiles with the name and nothing else, all of one size: three beside each other on a phone, more on a tablet, fewer with large letters. An empty place in the last line is the way to add one. The order is the user's; "Edit" changes it with arrows, because dragging does not work for everyone.
- **My daily recitation** is a collection, not a goal: no count, no tick, nothing that can be missed. Its ring shows where a sura is open, not that it was read.
- **Surahs** are the list of 114. The one being read has its number on a filled field and says "You are here" with the ayah. The way to the search is in the head of all four pages.
- **Juz** are 30 doors. The light in a door is the share read in the Khatm. A touch chooses one, and the panel above opens it.
- **Favorites** are whole suras and single ayahs. Ayahs that follow each other are shown as one passage. An ayah is named by its place and never by a part of its text; a touch shows it whole. Suggested ayahs are small, marked as such and can be hidden.
- **What you opened** is not what you read. It counts a sura after ten seconds, once per visit, for 90 days, and says so. Reading is counted under Progress only.
- A sura left in the middle asks where to go on. A short one opens at once.
- **Search** compares letters without vowel signs. What it shows is always the original text. When only the consonants match, it says so.
- Before anything is typed, it shows three questions it can answer. Below the field it can be limited to names, Arabic, one translation or one surah; a second touch takes the limit off. A question for a place, "Al-Kahf 10", shows that ayah whole before anything else. The found words are marked as whole words, never as a part of joined letters.
- It has no search by topic. That needs a list of topics from a source that names its scholars and allows its use; words in the translations are not the same thing, so the field does not promise it.
- The four pages also change with a swipe.
- A copied ayah carries its reference, the source of the text and the name of the translator.

## Amal and the counter (`ui/amal`, design/amal-v3 and design/amal-split)

- **The arch of beads** (`BeadArch.kt`, `BeadStage.kt`) has the shape of the arch of Today and stands on the green of the Quran tab. Its 33 beads are only a picture of the share of the goal: one as soon as something is counted, all of them only when the goal is reached. They claim nothing about a number. They begin at the lower start, in Arabic on the right.
- **Counting** (`Counting.kt`): a touch anywhere in the arch or on the white button counts one when the finger leaves. Each finger counts by itself, one that scrolls never does. What is seen is ahead of the store; everything is written in order by the app, not by the page, so that nothing is lost when the page is left. Tested in `CountingTest`.
- **What stands in the arch** (`InArch.kt`) is the counter last chosen today, otherwise the first open one. It never changes by itself while the page is open. If it is paused or deleted, the arch says how many are left and no other counter takes its place.
- While counting, only the number is drawn again, a bead that changes only becomes visible, and the row of this Amal says the new count.
- The large counter is the same arch; everything below its head counts. "Undo" and "In hand" stand in the head, out of the way of the thumbs. Held in landscape the white button stands beside the arch.
- **Pulling** (`CounterPull.kt`, design/amal-counter): in the tab one `BeadStage` is both counters, and a finger on the sheet brings it from one to the other; everything between them is only moved and scaled. A quarter of the way or a quick pull is enough. It begins only when the page stands at its top, never counts, and goes back from the lowest 72 dp. Tested in `CounterPullTest`.
- A name wider than the beginning of the arch stands lower, and the arch grows with it. A count too long for the arch gets smaller digits.
- **A shared Amal** shows its first unfinished part in the arch, and the 33 beads are about this part. The five marks below (`PartsRow.kt`) are about parts, not about prayers prayed; they do nothing when touched. When a part is finished all beads light up once, then the next part stands there. The list always shows the whole day.
- **In the hand** (`HandStage.kt`, `HandSheets.kt`): the arch shows the time instead of the count, and nothing in it counts. `data/HandReader.kt` holds the one reading of the whole app; it survives closing the app. The sheet shows what counts for the lock and what goes into the day before anything is added.

## Progress

Built after `design/progress-v3/`, in `ui/progress`. Three tabs under the green top: at a glance, Khatm, daily.

- **At a glance** (`GlanceTab.kt`, `domain/Glance.kt`): three arches for prayer, Quran and Amal of today, one sentence about the week, then tiles. An arch is there only for what the user keeps. Every tile opens what it is about.
- **Khatm**: the 30 juz as beads in an arch, the plan, and each juz as a field. **Daily**: seven days as bars, a touch chooses a day; the month, the totals, and the records of their own.
- There is no total score, no comparison, no row of days and no word about what is missing. An empty day is only quiet.
- Everything is worked out from what is stored (`ProgressFacts.kt`), off the main thread, the days in one reading. What is drawn from it is built once; the arches fill and the bars rise once after the app is opened.

## The short pause

Someone may switch on a pause of five seconds before their chosen apps open, also after the goals are done. It is off until they do.

- It comes only when an app is opened, never during use, and not again within ten minutes.
- "Not now" works at once and is the filled button. "Open" becomes available after the five seconds.
- Nothing is counted or judged. The question "why" stays optional.

## The widget (`widget/TodayWidget.kt`)

The next prayer with its time and how many of today's goals are done, on the sky of that part of the day (`ui/components/WidgetArt.kt` draws it as a bitmap; all words are text). `layoutFor` chooses the arrangement: small, middle or wide; with large letters the one with fewer things. The sky changes only when the widget is updated anyway, so it does not know sunrise. Without a place it shows only the goals. It follows the app's language and direction, not the phone's, and touching it opens Today.

## Sunrise

Sunrise is not a prayer. It never stands in the row of five, is never "next" and cannot be marked. On Today it is a short stroke across the way of the sun with one small line below; on the prayer page it is a thinner row that says that the time of Fajr ends.

## The Salah tracker (`ui/salah`, `domain/Salah.kt`)

A private journal, not a scoreboard.

- Only the user writes in it. The app never marks a prayer, never guesses and never calls one missed. A prayer without a mark is "not marked", and the page says that this only means nothing was written down.
- One touch says "prayed" and nothing more. A touch on a marked prayer opens its sheet, so that nothing is lost by accident: on time, late, in jama'ah or individually, or no mark.
- Until Fajr begins, the page still shows the day before, because Isha is prayed after midnight too.
- The circles differ in shape as well as colour: an empty ring, a full circle with a check, a pale one with a check for late.
- Summaries count what was recorded. No percentages, no streaks, no comparison with others, no red.
- It has no part in the app lock and gives no minutes. The backup asks each time whether to include it.

## Prayer times and the lock

Focus at prayer times is off until someone turns it on. The screen then says that a prayer time has begun and nothing more: it does not ask whether anyone prayed. The ways to open an app are the same as at any other time.

## Qibla (`ui/qibla`, `domain/Qibla.kt`)

A direction for prayer must never look more certain than it is.

- **What is calculated** (the direction from the place, by the great circle, from true north) and **what is measured** (where the phone points) are shown apart. The calculation is tested against GeographicLib and the Adhan library. The declination comes from Android's `GeomagneticField` and is added in one place only, `Pointing.trueNorth`.
- **What the compass is worth** is only what the sensors report: the accuracy of the magnetic sensor, the phone's own estimate of the heading error if it gives one, and whether the strength of the field fits the place (0.65 to 1.5 times the expected one). No percentages, and "calibrated" is never claimed.
- Not calibrated, something magnetic near, not flat, no compass, or a place too rough so close to the Kaaba: the page says which, says what helps, turns the Kaaba pale and confirms nothing. A phone without a magnetic sensor gets a circle with north on top, never an invented heading.
- **Facing the Qibla** is confirmed within 4° held for 0.4 s, and ends beyond 7°, so that a trembling hand does not repeat it. The ring then turns Emerald and light rises in it, as in the door, with one light tap.
- Two checks do not depend on magnets: a map with the user in the middle, where the straight line is the true direction, and the place of the sun.
- The place is the one of the prayer times. Only approximate location is asked for: it moves the direction by less than a degree beyond about 120 km from the Kaaba. The sensors run only while the page is open.

## Colours: Emerald Serenity (`ui/theme/Color.kt`)

Emerald carries the app, white pages give it room (deep green ones in the dark), and warm light stands only for light: the sun, the next prayer and what is done.

| Name | Value | Used for |
| --- | --- | --- |
| Deep | `#0B3B2E` | Lock screen, panels |
| Emerald | `#0A6B4F` | Actions and progress in the light theme |
| Mint | `#8FD9BC` | Actions and progress in the dark theme, frame of the door |
| Glow | `#FFE7B3` | The sun, the light in the door, the next prayer. In the dark theme the light of a juz is green: `#3A7A63` to `#2B6450`, with white numbers |
| Date | `#7A5420` | Waiting changes, lock goals |

There is no red, also not for errors. A state is always written in words too. `ColorContrastTest` checks every pair for WCAG AA.

## Letters (`ui/theme/Type.kt`)

- Bengali and Latin: Anek Bangla, one family for both scripts.
- Arabic interface: the phone's own Arabic font.
- Quran: one font only, made from DigitalKhatt's Old Madina by `content/fonts/build_quran_font.py`. The Quran text and the lines of the Mushaf page are content and are never changed. The only thing left out when drawing is the space before a pause sign, which would push the sign onto the next letter (`QuranDisplay.kt`).

Lines are higher than Material's defaults, because Bengali and Arabic have signs above and below the letters.

## Building a screen

- `SubScreen` for the pages behind the tabs and `CardScreen` for those behind the settings, `Group` for things that belong together, `LineItem` / `SwitchRow` / `ChoiceRow` / `ValueRow` / `AdjustRow` for rows, `RowLine` between them.
- `tight()` between a name and the smaller words under it; the font itself leaves room there.
- `Tabs` for two or three pages beside each other.
- Fields with a ring (`TodayGoals`) for the goals of today, `Chips` for a few short choices.
- A field for touching words is wider than the words: `Modifier.outset(10.dp)` before `clip(...)`, and the same padding inside. Without it the round corners cut the first letter.
- The tall door (`tallDoor()` in `TallDoor.kt`) for a page about a time of day (prayer times, Ramadan), the arch of beads (`BeadStage`) for a count, `MonthGrid` for every calendar.
- `FormField` for something to write, `OnOff` for a switch, `LightSlider` for a slider, `ReminderRow` for a switch with a time.
- `MainButton` for the one main action, `SideButton` and `QuietButton` beside it, `Notice` for something worth knowing now, `EmptyState` for a page without anything yet, `FormSheet` for a form.
- `Space` has the distances: 20 dp to the edge of the screen, 20 dp inside a surface, 24 dp between groups, at most 640 dp wide.
- Touch targets are at least 48 dp. A row with a switch turns as a whole.
- Motion only answers what the user did, and is short. The Quran page has none beyond turning it, in under a quarter of a second; when the phone asks for less motion, pages change at once.

## Words

Say what something does. No blame, no streaks that can be lost, no earning of minutes, no upgrades and no urgency.
