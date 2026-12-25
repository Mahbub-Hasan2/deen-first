# Design system

The tokens and components in short: [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md). Why it looks as it does: [PREMIUM_DESIGN_DIRECTION.md](PREMIUM_DESIGN_DIRECTION.md).

Deen First puts the user's own Quran and Amal goals for the day before the apps they chose. The design has one job: to make that order clear, and then to get out of the way.

## The door

The mark of the app is a door with a pointed arch (`ui/components/Door.kt`). Light rises in it as the goals of the day are done. It appears where the order matters: on the lock screen, in Deen Focus, in the counter, in the first steps, on About and as the app icon.

- It shows how far the user's own list is. It never measures worship, and no text may suggest that it does.
- It is a shape, not calligraphy. Quran text is never used as decoration.

## Today

The first screen is a companion for the day, not a dashboard. It answers in this order: when is the next prayer, what comes before my apps, and what is left of today's goals. What else the app can do stands at the end. The parts are listed in [HOME_DASHBOARD_REDESIGN.md](HOME_DASHBOARD_REDESIGN.md).

- **The prayer panel** (`ui/today/Sky.kt`) has the colour of the hour, from the calculated prayer times. The next prayer is the largest thing on the page, with its time and the time left. It stands under the way of the sun, which rises at sunrise and sets at Maghrib; the light goes as fast as the clock. Fajr and Isha lie on the horizon outside it. A filled dot means that the time has come, a ring that it is still to come. After Isha the whole way is a quiet line. On a low screen or with very large letters this way is left out, because the goals need the room.
- **The five prayers** (`DayPrayers` in `ui/salah/SalahParts.kt`) lie half on the sky, with the time and the user's own mark for each. The next one has a ground of its own, the present one is written stronger. This is about the clock, never about whether someone has prayed. TalkBack says the same in words.
- **The day:** the words "1 of 4 done" and a line of the same length.
- **Open goals first.** Reading has a place of its own with the only filled button and the place where the reader stopped. The goals that come before the apps follow under their own heading, then the others: plain rows with a ring; a counter has one button.
- **What is done moves down** to its own part. It is smaller, has a tick, and has no button that looks like something is left. Reading more or counting on stays possible. Paused goals and rest days stand below the open ones.
- **Deen Focus** (`FocusPanel.kt`) is one row below the goals and says what the app lock does at this moment. It never calls the lock active while nothing could be held back.
- **When a goal is reached** the row moves down, the phone gives a light touch, and the line under the title says so for six seconds, also to TalkBack and also after coming back from reading. No praise, no points.
- A small lock beside a name means that the lock asks for this goal. It is shown only while the lock works.

## Icon and opening

The app icon is a door that stands open at night: two plain leaves, golden light falling on the way in, and the moon. Nothing else belongs in it: no ornament, no outlines, no text. Gold is kept for this door and is used nowhere as a button.

- Opening the app from its icon shows the same door on a dark wall; it opens and Today appears through it (`ui/components/Opening.kt`). It takes under a second, waits for nothing else, and does not come after a notification or the lock screen.
- The light on the way of the day walks to its place once. A ring springs a little when its goal is reached. Nothing else moves by itself.
- `ic_splash.xml` and `Opening.kt` must keep the same door size.

## Settings

Every row says what it is set to now. Language and theme open a sheet with the choices. What the app does with data, and that a backup is not encrypted, stands beside the backup itself. The things people change most come first: Quran goal, app lock, reminders, prayer times. A setting that also exists elsewhere uses the same editor in both places.

## Icons, sizes and spacing

- An icon before a name is always an `IconMark`: 22 dp in Emerald on a 40 dp sage ground, on every screen. No icon has a colour of its own.
- Buttons are at least 52 dp high, everything else that can be tapped at least 48 dp. Groups have 22 dp corners, 20 dp inside and 24 dp between them.
- `+` is only for adding and counting on, a tick only for something done or chosen.

## Reading the Quran

Nothing may stand between the reader and the text.

- The page has a warm paper colour, dark ink and Emerald for the ayah signs and sura panels. No cards, no shadows, no lines around the page.
- "Only the Quran" shows the lines of the printed page; "With translation" shows ayah by ayah. The place is kept when changing between them.
- The name at the top opens "go to": page, sura and ayah, juz, favorites.
- Pages are turned by the finger, from right to left as in the printed book, or with the two buttons. Sliding is usual; folding, fading and one long page can be chosen.

## The Quran tab

The tab is the reader's own shelf. The full directory stays one touch away.

- **Continue reading** stands above everything and always holds the place of the main reading. A visit from the shelf, such as Al-Mulk in the evening, never moves it; that place gets a quiet line of its own.
- Its bar shows the place in the surah, "Ayah 100 of 176". That is where the reader stands, not a claim that all before it was read. A Khatm keeps its own line with its own numbers.
- **Common surahs** are cards with the name and nothing else, all of one size: two beside each other on a phone, four on a tablet, one with very large letters. The order is the user's; the pencil changes it with arrows, because dragging does not work for everyone. "See all" opens the list of 114.
- **My daily recitation** is a collection, not a goal: no count, no tick, nothing that can be missed.
- **Favorites** are whole suras and single ayahs. Ayahs that follow each other are shown as one passage. Each ayah shows its first words, by which it is known sooner than by a page number. Suggested ayahs are small, marked as such and can be hidden; on the first page they are gone once there is a favorite.
- **What you opened** is not what you read. It counts a sura after ten seconds, once per visit, for 90 days, and says so. Reading is counted under Progress only.
- A sura left in the middle asks where to go on. A short one opens at once.
- **Search** compares letters without vowel signs. What it shows is always the original text. When only the consonants match, it says so.
- Before anything is typed, it shows three questions it can answer. The sign in the field limits it to names, Arabic, one translation or one surah; a limit that is on stands below the field and goes with one touch. The found words are marked as whole words, never as a part of joined letters.
- It has no search by topic. That needs a list of topics from a source that names its scholars and allows its use; words in the translations are not the same thing, so the field does not promise it.
- The four pages also change with a swipe.
- A copied ayah carries its reference, the source of the text and the name of the translator.

## Progress

Khatm and the daily history are two tabs, because they answer two questions: how far the Quran has been read, and what each day held. In the calendar a full circle is a day with all goals done, a pale one a day with some, a ring is today, and days still to come are quiet numbers. An empty day has no mark at all.

## The short pause

Someone may switch on a pause of five seconds before their chosen apps open, also after the goals are done. It is off until they do.

- It comes only when an app is opened, never during use, and not again within ten minutes.
- "Not now" works at once and is the filled button. "Open" becomes available after the five seconds.
- Nothing is counted or judged. The question "why" stays optional.

## The widget (`widget/TodayWidget.kt`)

The next prayer with its time, a bar and how many of today's goals are done, on the green of the sky. Without a place it shows only the goals. It follows the app's language and direction, not the phone's, and touching it opens Today.

## Sunrise

Sunrise is not a prayer. It never stands in the row of five, is never "next" and cannot be marked. On Today it is where the way of the sun begins, with its time in one small line below; on the prayer page it is a thinner row that says that the time of Fajr ends.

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

Emerald carries the app, warm ivory gives it room, and warm light stands only for light: the sun, the next prayer and what is done.

| Name | Value | Used for |
| --- | --- | --- |
| Deep | `#0B3B2E` | Lock screen, panels |
| Emerald | `#0A6B4F` | Actions and progress in the light theme |
| Mint | `#8FD9BC` | Actions and progress in the dark theme, frame of the door |
| Ivory | `#F8F5EC` | Light background |
| Glow | `#FFE7B3` | The sun, the light in the door, the next prayer |
| Date | `#7A5420` | Waiting changes, lock goals |

There is no red, also not for errors. A state is always written in words too. `ColorContrastTest` checks every pair for WCAG AA.

## Letters (`ui/theme/Type.kt`)

- Bengali and Latin: Anek Bangla, one family for both scripts.
- Arabic interface: the phone's own Arabic font.
- Quran: one font only, made from DigitalKhatt's Old Madina by `content/fonts/build_quran_font.py`. The Quran text and the lines of the Mushaf page are content and are never changed. The only thing left out when drawing is the space before a pause sign, which would push the sign onto the next letter (`QuranDisplay.kt`).

Lines are higher than Material's defaults, because Bengali and Arabic have signs above and below the letters.

## Building a screen

- `SubScreen` for every page behind the tabs, `Group` for things that belong together, `LineItem` / `SwitchRow` / `ChoiceRow` / `ValueRow` / `AdjustRow` for rows, `RowLine` between them.
- `tight()` between a name and the smaller words under it; the font itself leaves room there.
- `Tabs` for two or three pages beside each other.
- `GoalLine` for an open goal of today, `DoneLine` for one that is reached, `Chips` for a few short choices.
- `MainButton` for the one main action, `SideButton` beside it, `Notice` for something worth knowing now, `Tag` for a short state, `EmptyState` for a page without anything yet, `FormSheet` for a form.
- `Space` has the distances: 16 dp to the edge of the screen, 20 dp inside a group, 24 dp between groups, at most 640 dp wide.
- Touch targets are at least 48 dp. A row with a switch turns as a whole.
- Motion only answers what the user did, and is short. The Quran page has none beyond turning it, in under a quarter of a second; when the phone asks for less motion, pages change at once.

## Words

Say what something does. No blame, no streaks that can be lost, no earning of minutes, no upgrades and no urgency.
