# Testing report

## Baseline, commit `7ecd7b0`, 25 December 2026

| Check | Result |
| --- | --- |
| Unit tests | 201 run, 0 failed |
| Lint | 0 errors, 14 warnings |
| Releases `fdroid`, `play` | Both build; no `INTERNET` permission in either |
| Checksums of the content | 7 of 7 match |

New tests for suspected defects, run against the unchanged code:

| Test | Result before the change |
| --- | --- |
| `fastTapsAreAllCounted` | Failed: 1 to 2 instead of 200 |
| `aReminderFortyMinutesLateIsStillShown` | Failed: nothing shown |
| `aDamagedSettingsFileDoesNotStopTheApp` | Failed: `CorruptionException` |

## After milestones 1 to 5, 25 December 2026

| Check | Result |
| --- | --- |
| Unit tests | 210 run, 0 failed (9 new) |
| Lint | 0 errors, the same 14 warnings |
| Releases `fdroid`, `play` | Both build, 5.20 MB; no `INTERNET` permission in either |

| Milestone | Proof |
| --- | --- |
| 1, count every tap | `fastTapsAreAllCounted`: 200 taps at once count 200 |
| 2, late reminders | `RemindersTest` (3 new), `remindersThatAndroidHeldBackAreStillShown`, `aPrayerRunsUntilTheNextAndFajrOnlyUntilSunrise`. The delay itself was simulated, not seen on a phone |
| 3, damaged settings | `aDamagedSettingsFileStartsEmptyInsteadOfStoppingTheApp`; a second test makes sure that all six files are opened this way |
| 4, way back from the counter | `aCounterWhoseAmalIsGoneStillHasAWayBack`; fails without the change |
| 5, rail and names | Pictures: 320, 360, 780 × 360 and 840 × 1100 dp, light and dark, Bengali, English, Arabic, letters at 200 %. Tapping the rail opened the page. No automated test |

## How things are tested

- Rules: plain JUnit.
- Storage, backup, migrations, alarms, notifications, widget, lock service: Robolectric with Android 15 behaviour.
- Screens: drawn by Robolectric and looked at by a person or agent. This is no substitute for a phone.

## Not tested

These need a real phone and are **not** claimed to work better than the code suggests:

- TalkBack from start to end
- The moment at which alarms really arrive, in deep sleep and on phones that stop apps to save battery
- Compass, location
- Battery use of the standard lock mode
- The lock on phones of different makers
- Updating an installed app over an older version (the migrations of the database are tested)

## Blocked features, branch `feature/blocked-features`, 25 December 2026

| Check | Result |
| --- | --- |
| Unit tests | 249 run for each of the two versions, 0 failed (39 more than before) |
| Lint | 0 errors; 15 warnings (`fdroid`), 14 (`play`). One error found on the way, a permission check that lint could not follow, was fixed |
| Releases `fdroid`, `play` | Both build, 5.31 MB; no `INTERNET` permission in either |
| Checksums of the content | 9 of 9 match |

| Part | Proof |
| --- | --- |
| Protected backup | `BackupCryptoTest`: right password, wrong password, changed and cut files, limits of the key derivation. `BackupTest`: locked backup saved and restored, records only with consent, older files |
| Database 5 to 6 | `updatingFromVersion5…`: old rows are unchanged |
| Hijri calendar | `HijriMonthTest`: months, correction, change of year. Pictures in Bengali and English |
| Fasting record | `FastingTest`: marks, corrections, sums, future days refused. Pictures in Bengali and Arabic |
| Adhan | `AdhanTest`: when it may sound and when not, own recording for Fajr, stop button, unplayable file, play, pause, end, only sound files accepted, removed by "delete everything". The sound itself was simulated |
| Duas and sura names | `VerifiedContentTest`: nothing without source and licence is shown, no review without a record, every place exists, 114 names complete and in place |
| Pages | Drawn at 320 and 360 dp, light and dark, Bengali, English and Arabic (right to left), and looked at |

Not tested: a real adhan on a phone, with the screen off and with Android 17's limits for sound from the background; TalkBack on the new pages; saving to and opening from a real file app.

## Prayer times, Hijri dates and Ramadan, branch `feature/prayer-ramadan-accuracy`, 25 December 2026

| Check | Result |
| --- | --- |
| Unit tests | 278 run for each of the two versions, 0 failed (29 more than before) |
| Lint | 0 errors; 15 warnings (`fdroid`), 14 (`play`), as before |
| Releases `fdroid`, `play` | Both build, 5.36 MB; no `INTERNET` permission in either |

| Part of the request | How it was tested |
| --- | --- |
| Doha, Dhaka, London, New York, Oslo; all 19 methods, both Asr rules | `PlacesTest`: every ninth day of 2027, times in order and on the right day |
| Published timetables | `agreesWithPublishedTimetables`, 101 days; Dhaka on 9 February 2027 within 2 minutes of the announced times |
| Summer time | `summerTimeMovesTheClockAndNotTheSun`: London and New York, both changes of 2027 |
| Time zones | `thePlaceAndNotThePhoneDecidesTheTimes` |
| High latitude | Three rules in Oslo at midsummer; no invented times in Tromsø |
| Hijri dates | `HijriCalendarTest`, 372 months compared with Android's arithmetic calendar |
| Countdown, day, end | `RamadanStateTest`: every day of two years |
| Suhoor, Iftar, minutes of care | `FastTimesTest` |
| Reminders | `RamadanRemindersTest`: only in Ramadan, first and last day, Iftar together with Maghrib. Restart and change of clock use the same receiver as before |
| Backup | New settings saved, deleted and restored |
| No place given | No times, nothing invented |
| Pages | Drawn in Bengali, English and Arabic, light and dark, 320 and 360 dp, before and (with a moved clock) during Ramadan, and looked at |

At that time not applicable: online synchronisation. See the last section.

Not tested: a real phone, real alarms for Suhoor and Iftar, a real reading of the place, TalkBack on the new page.

## Prayer time sources by region, same branch, 25 December 2026

| Check | Result |
| --- | --- |
| Unit tests | 289 run for each of the two versions, 0 failed (11 more) |
| Lint | 0 errors; 15 and 14 warnings, as before |
| Releases `fdroid`, `play` | Both build, 5.41 MB; no `INTERNET` permission in either |
| Pages | Prayer times, comparison and settings drawn and looked at: Bengali, English (320 dp) and Arabic; settings in Bengali only |

What was compared, and with which result: [PRAYER_SOURCE_VALIDATION.md](PRAYER_SOURCE_VALIDATION.md).

## Updates from the internet, 25 December 2026

| Check | Result |
| --- | --- |
| Unit tests | 304 run for each of the two versions, 0 failed (15 more) |
| Lint | 0 errors; 15 and 14 warnings, as before |
| Releases `fdroid`, `play` | Both build, 5.44 MB. New permissions: `INTERNET`, `ACCESS_NETWORK_STATE` |
| Real download | Read once from GitHub through the app's own code, on a computer. Not on a phone; the daily job was only checked to be scheduled |
| Pages | Settings and privacy in Bengali, calendar in Bengali and English (320 dp) drawn and looked at |

### With Google's holiday calendar

| Check | Result |
| --- | --- |
| Unit tests | 310 run for each of the two versions, 0 failed (6 more) |
| Lint, releases, permissions | As above: 0 errors, both build, no further permission |
| Real download | The calendars of 24 countries read through the app's own code, on a computer |
| Comparison | 58 of 59 months agree with a separate collection; the country of the other one was left out |
| Not tested | A phone, and the days around a real sighting. The next one that the calendar can show is the start of Shaban (Bangladesh, Pakistan) and Ramadan 1448 |
