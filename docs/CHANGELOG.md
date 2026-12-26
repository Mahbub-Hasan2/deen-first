# Changelog

Changes since the audit of December 2026. Earlier history is in the pull requests.

## Unreleased

- Duas and adhkar: 37 hadiths with supplications and adhkar were added, whole and unchanged from HadeethEnc.com, in sections: morning and evening, night, prayer, every day, in need, at any time. Of the supplications in the Quran the 15 most recited ones stayed. A scholar's review is still open, and the page says so.
- The page "Duas and adhkar" is new: first the occasions, then the duas of one, then the dua itself in large letters with its meaning and how often it is said. A swipe leads to the next. The whole hadith, its grade, source and review are under "Details".
- Today is calmer: no row for adhkar and no heading above the shortcuts, which are now duas, tasbih, calendar and everything else. Ramadan has its row from ten days before it. Below the door stand only the place and that the times are calculated; the method is on the page of the prayer times.
- Ten Bengali sura names are spelled as in the Bengali Wikipedia; in some of them letters had run together.
- New app icon: a D whose first stroke is lit, on green, with a one-colour version for themed icons. The opening screen, the notifications, the store icon and the banners show it too; when the app opens, the lit stroke becomes the way in. Inside the app the door still shows how far the day's list is. All files are in `docs/brand/`.
- New design, part 1 of 6 (see `design/`): white pages, or deep green ones in the dark, with lists directly on the page and hairlines between the rows; round tabs; a bar below without a mark behind the open page. The living door (`SkyDoor`) is built. The colours of the reader and of the page of the app lock are unchanged.
- New design, part 2 of 6: Today. The living door shows the next prayer, the way of the sun and the five prayers; a touch on a prayer notes it, a second touch or a long press opens its sheet. The goals are rings with one bar and one action; everything else about a goal is behind the button with three dots or a long press. Deen Focus, adhkar and Ramadan are plain rows, and the bar below is a little lower. On a low screen and with large letters the prayers stand below the door. What counts as done, and what the lock asks for, is unchanged.
- New design, part 3 of 6: the Quran. The tab opens with the Mushaf at the reader's place, two whole pages as in the reader. Below it are today's amount and a bar for each juz, then what was opened lately, the common surahs and the daily recitation. The list of surahs marks the one being read; the 30 juz are doors with the light of the Khatm. Favorite surahs are now chosen and put in order on the page of favorites. In the reader a touch on an ayah opens what can be done with it; the choice between the two views stands in the reading settings while the printed page is open. Search, history and the sheets have their new look. The text, the counting of what was read and the colours of the reader are unchanged.
- New design, part 4 of 6: Deen Focus. Three steps lead to it (what comes first, which app waits, Android's permissions), and coming back later opens the first one that is missing. Its page shows the goals on a line, the door and the apps; below it are the rules, each with what it is set to. The lock screen shows the next goal in the door with one button, which leads to where the goal is done, for a counted one straight to its counter. During the short pause light fills the door. How it looks can be seen before, without opening or counting anything. No rule, waiting time or way of opening was changed.
- New design, part 5 of 6: the rest. The prayer times of a day, or of Suhoor and Iftar, stand in a large door. The Hijri calendar, the fasting record, the prayer record and the days share one kind of month. Amal and the counter show the count as light in a door. Settings has fewer rows: the theme is chosen in place, and backup, restoring and privacy are behind one row. "See all" on Today opens a page with everything the app has. The first steps, reminders, adhan, prayer settings and About have the new rows and buttons. No calculation, rule or stored data was changed.
- New design, part 6 of 6: every screen compared once more with its drawing. About and the first page of the welcome show the app icon. Form fields, short notes and choices with a line of explanation are as close as drawn. In the dark theme the light in a count and in the 30 doors of the Khatm is a quiet green. With very large letters rows put a long value or an Arabic name below their text, so that no word is broken. A screen reader knows the names of pages as headings and the grip of a sheet by name. The Fdroid debug APK of every pull request is kept for 7 days.
- The widget has a sky, a door and three arrangements for small, middle and wide sizes (from Android 12; before that the one that fits). It is still updated at the next prayer, at midnight and when a goal changes.
- An ayah is never shown in part any more. Lists name it by its sura, number and page; the results of a search show it whole.
- Quran tab: common surahs by name only, a clearer place for going on, lighter favorites, no empty parts, pages that change with a swipe, and room for tablets.
- Quran search: a filter for names, Arabic, each translation or one surah; "Al-Kahf 10" as a place; words in any order; the found words are marked.
- Fixed: Bengali words with য়, ড় or ঢ় were hardly found in the translation when the keyboard wrote the letter as two signs.
- The English texts now write "surah".
- Redesign: warm ivory pages, a new order on Today, and "More in Deen First" for features that were hard to find. See [UI_UX_IMPLEMENTATION_REPORT.md](UI_UX_IMPLEMENTATION_REPORT.md).
- The app lock is now called Deen Focus. Today and its page say what it does at this moment, also when a permission is missing, and its goals can be chosen in one place. How it blocks is unchanged.
- Prayer times as a line through the day; Amal shows what is done today; the Quran tab shows the Arabic name of the sura.

- Audit of the whole project: [PROJECT_AUDIT.md](PROJECT_AUDIT.md), [FEATURE_INVENTORY.md](FEATURE_INVENTORY.md), [PRODUCT_GAP_ANALYSIS.md](PRODUCT_GAP_ANALYSIS.md), [UX_REDESIGN_PLAN.md](UX_REDESIGN_PLAN.md), [TECHNICAL_ARCHITECTURE.md](TECHNICAL_ARCHITECTURE.md), [IMPLEMENTATION_ROADMAP.md](IMPLEMENTATION_ROADMAP.md), [TESTING_AND_VALIDATION_REPORT.md](TESTING_AND_VALIDATION_REPORT.md).
- Counter and Today: every tap is counted, also when they come very fast (B1).
- Reminders: without permission for exact alarms, Android may bring a reminder up to an hour late or more. It is now still shown for 90 minutes, goals only on their own day and a prayer only while its time runs. Reminders that became due during the delay are shown too (B2).
- A settings file that was damaged, for example by a full disk, no longer keeps the app from opening. That one file starts empty; the database is not touched (B3).
- The counter page always has a way back, also when its Amal is gone (B4).
- Tablets and phones held in landscape have the four tabs beside the page instead of below it. Phones held upright are unchanged (U1).
- The names in the bottom bar are no longer cut when Android's letters are very large (U2).
- Backup: can be protected with a password. The content is encrypted on the phone; a forgotten password cannot be recovered. Older backups are still read.
- Hijri calendar by month, with the Gregorian days. The dates are calculated, and the page says so.
- Fasting record: every day is marked by the user; make-up fasts, earlier Ramadans, months and years.
- Adhan: a recording from the phone can be played at prayer times, with its own one for Fajr. The app brings none, because none with a documented licence was found.
- Duas from the Quran, marked as not yet reviewed by a scholar.
- Sura names in Bengali.
- Ramadan: countdown, day, end of Suhoor, Iftar and the timetable of the month, with minutes of care that only the user sets. Reminders for Suhoor, Iftar, the evening before Ramadan and sunrise, all off at first.
- Hijri dates: the first day of a single month can be set after an announcement; a second calculated calendar can be chosen. The shift of all months is now only on the calendar page, no longer also in Settings.
- Prayer times: a time that the user changed says so and shows the calculated one; a note when the chosen method is not the usual one of the country; a choice of rule for short nights far north and south.
- With internet, the app reads announced first days of Hijri months and corrections of prayer times about once a day. Nothing about the user is sent; it can be turned off, and everything works without it. See [ONLINE_OFFLINE_SYNC_ARCHITECTURE.md](ONLINE_OFFLINE_SYNC_ARCHITECTURE.md).
- Prayer times: "Based on" below the times says method, kind of source, place, time zone and day; "Why these times?" explains them. Settings have their own page, methods can be compared side by side, and the usual settings can be restored. See [REGIONAL_PRAYER_SOURCE_SYSTEM.md](REGIONAL_PRAYER_SOURCE_SYSTEM.md).
- When the method or Asr rule is not the usual one of the country, the app asks once whether to take the usual one. Asr shows today's time for both rules.
- Two more methods: Tehran, and the Leva Institute in Qum.
- A place far from every listed town is no longer given the usual method of the phone's country.
- The full report: [IMPLEMENTATION_REPORT.md](IMPLEMENTATION_REPORT.md). What still has to come from outside: [REMAINING_EXTERNAL_REQUIREMENTS.md](REMAINING_EXTERNAL_REQUIREMENTS.md).
