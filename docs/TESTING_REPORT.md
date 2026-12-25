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
