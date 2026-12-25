# Feature inventory

What is in the app, judged from the code and from running it, not from the existence of a screen. State at commit `7ecd7b0`; later changes are in [CHANGELOG.md](CHANGELOG.md). B1 to B4, the bar in landscape and on tablets, and its cut names have been corrected since; see the [roadmap](IMPLEMENTATION_ROADMAP.md).

**How it was checked.** *Code*: the implementation was read. *Test*: an automated test runs the behaviour (Robolectric, real Room and DataStore). *Picture*: the screen was drawn in a test and looked at. Nothing here was checked on a real phone during this audit; what that leaves open is in [TESTING_AND_VALIDATION_REPORT.md](TESTING_AND_VALIDATION_REPORT.md).

**Classes.** Fully working, needs improvement, partially implemented, present but broken, missing, not applicable.

| Feature | Class | What exists | Checked by | Open points |
| --- | --- | --- | --- | --- |
| Today (home) | Needs improvement | Next prayer with countdown, day line, goals, Salah record, next step | Code, test, picture | With letters at 200 % the top fills the screen; in landscape little is left under it |
| Quran reader | Fully working | Ayah list and Mushaf page view, go-to, paper themes, page turning, place kept | Code, test, picture | Ayahs read before midnight are not counted again for the new day while the same page stays open |
| Arabic text and font | Fully working | Tanzil Uthmani text, one Mushaf font, checksums | Test (checksums, glyphs, lines) | Review by a native reader is still needed |
| Translations | Fully working | English and Bengali, each can be turned on | Code, test | Two translations only |
| Sura names in Bengali | Fully working | Names from Wikidata (CC0), numbers and Arabic names compared with Tanzil | Test | Spelling not reviewed by a person |
| Bookmarks, favourites, personal library | Fully working | Bookmarks, favourite suras, daily passages, shortcuts, history | Test | |
| Quran search | Fully working | Arabic without marks, both translations, names, places | Code, test | |
| Reading progress and Khatm | Fully working | Progress by ayah, juz grid, plan with forecast and rest days | Test (32 tests) | |
| Quran audio | Missing | | | Needs a licence, and files that are bundled (large) or downloaded (the app has no internet permission) |
| Prayer times | Fully working | 19 methods, two Asr rules, own correction, city list, optional approximate location | Test against published tables | One day of the Bangladesh timetable compared; see PRAYER_TIME_ACCURACY_AUDIT.md |
| Sunrise | Fully working | Shown apart from the five prayers | Test | |
| Salah tracker | Fully working | Private record for five prayers, week and month | Test, picture | |
| Amal tracker | Present but broken in one case | Counters and yes/no Amal, targets, lock goals, own reminder | Test | **Fast taps lose counts** (B1) |
| Tasbih counter | Present but broken in one case | Full-screen counter with haptics at 33, 100 and the target | Test, picture | **B1**; a blank page without a way back if the Amal is gone (B4) |
| Morning and evening Adhkar | Partially implemented | The last three suras with their references; can be ticked off as an Amal | Test | Texts from the hadith are missing: they need permission and a scholar |
| Dua library | Partially implemented | 31 supplications of the Quran, marked as not yet reviewed | Test | Duas from the hadith: same condition |
| Qibla | Fully working | Great circle, compass with trust levels, map, sun | Test (21 tests), picture | Real sensors cannot be tested here |
| Ramadan | Fully working | Countdown, Suhoor, Iftar, timetable of the month, reminders | Test, picture | Not yet seen on a real phone |
| Hijri date and calendar | Fully working | Two calculated calendars, first day of a month set by the user, shift of all months, month view | Test | Changes at midnight, not at Maghrib |
| Fasting record | Fully working | Days marked by the user, make-up fasts, months and years | Test | |
| Islamic learning | Missing | | | Needs content that is written and reviewed by qualified people |
| Audio centre | Missing | | | See Quran audio |
| Progress and statistics | Fully working | Khatm, calendar, week, totals, reasons | Test, picture | |
| Reminders | Needs improvement | Quran, Amal, Khatm, each prayer, before a prayer, quiet hours | Test | **Silently dropped when Android delivers late** (B2) |
| Adhan sound | Partially implemented | Plays recordings the user adds, at prayer times | Test | No bundled recording: needs a licence. Not yet heard on a real phone |
| Widget | Fully working | Next prayer and goals of today | Test | One size and design |
| Focus times | Fully working | Weekly focus times and focus around prayers | Test | |
| App lock | Fully working | Three modes, limits, pause before opening, emergency opening, waiting time for softer rules; phone, SMS, settings and launcher can never be blocked | Test (29 tests) | A daily limit ignores use that began before midnight. Looks once per second in the standard mode |
| Settings | Fully working | | Code, picture | |
| Languages | Fully working | English, Bengali, Arabic, all strings present in each | Test (parity) | Arabic needs a native review |
| RTL | Fully working | Mirrored layout, start and end throughout | Picture | |
| Dark mode | Fully working | Light, dark, system; WCAG AA pairs tested | Test, picture | |
| Tablets and landscape | Needs improvement | Works, content is centred | Picture | The bottom bar is stretched, and takes a fifth of a phone in landscape |
| Offline | Fully working | No internet permission in either release | Test, release check | |
| Local database | Fully working | Room, version 5, migrations 1 to 5 tested | Test | Not encrypted beyond Android's own storage encryption |
| Settings files | Needs improvement | Six DataStore files | Test | **A damaged file stops the app from opening** (B3) |
| Backup and restore | Fully working | One JSON file, encrypted with a password if wanted, checked completely before anything changes | Test | Database and settings are written one after the other, not as one step |
| Data export and deletion | Fully working | The backup is the export; everything can be deleted | Test | |
| Accessibility | Needs improvement | Labels, headings, 48 dp targets, live regions, large letters | Code, picture | Names in the bottom bar are cut at 200 %. TalkBack was not run |
| Permissions | Fully working | Nine, each asked for when needed and explained | Test (exact list) | |
| App icon | Fully working | Adaptive and themed | Code | |
| Accounts, cloud, ads, payments, tracking | Not applicable | Excluded on purpose | Test | |
