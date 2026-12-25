# Changelog

Changes since the audit of December 2026. Earlier history is in the pull requests.

## Unreleased

- Today redesigned: the sun goes its real way from sunrise to Maghrib above the next prayer, the times and marks of the five prayers stand in one card, and the Quran has a deep card of its own. Deen Focus and Ramadan are two quiet rows, adhkar stand in one place, and "Show all" opens a page with everything.
- Fixed: the phone's clock and battery were hardly visible on Today after scrolling down.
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
