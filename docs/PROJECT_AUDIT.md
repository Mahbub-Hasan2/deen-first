# Project audit, December 2026

Audit of the existing app before the upgrade on branch `feature/deen-first-complete-upgrade`. Starting point: commit `7ecd7b0` (tag `pre-upgrade-2026-12-25`, kept locally).

## Result in short

The app is in good order: it builds, all 201 tests pass, neither release asks for the internet, and almost every feature that is shown really works. The audit found **four defects** (three confirmed by a failing test, one by reading the code) and **three weaknesses in the layout**. The largest gaps in content (Adhkar, Duas, audio) cannot be closed with code: they need verified, licensed sources.

## Protection

- The working tree was clean; there were no uncommitted changes, stashes or unpushed commits.
- No keys, keystores, passwords or `local.properties` are tracked, now or anywhere in the history (searched by name and pattern).
- Work happens on its own branch. Nothing is pushed without the owner's permission.

## Baseline

| Check | Result |
| --- | --- |
| Unit tests (`testFdroidDebugUnitTest --rerun`) | 201 run, 0 failed, 0 skipped |
| Lint | No errors, 14 warnings |
| Release `fdroid` | Builds, 5.20 MB, no `INTERNET` permission |
| Release `play` | Builds, 5.20 MB, no `INTERNET` permission |
| Checksums of the bundled content | All 7 files match |

## Defects

| No. | Severity | What happens | Cause | Evidence |
| --- | --- | --- | --- | --- |
| B1 | High | Fast tapping loses counts, in the counter and on Today | `GoalRepository.addToAmal` reads the number and writes it back in two steps; every tap runs on its own | Test: 200 taps at once counted 1 or 2. This is the worst case; a person tapping loses far fewer |
| B2 | High | A reminder does not come at all, without a word | Without permission for exact alarms, Android may deliver [up to an hour late](https://developer.android.com/develop/background-work/services/alarms), and that permission is [off by default since Android 14](https://developer.android.com/about/versions/14/changes/schedule-exact-alarms). The app threw away everything later than 30 minutes | Test: a reminder 40 minutes late is not shown |
| B3 | Medium | If a settings file is damaged (for example by a full disk or a dying battery), the app cannot be opened any more | The six DataStore files have no way to handle a damaged file | Test: `CorruptionException` when reading |
| B4 | Low | The counter page is blank and has no back button when its Amal no longer exists | `AmalCounter` returns without drawing anything | Read in the code |

## Weaknesses in the layout

| No. | What | Evidence |
| --- | --- | --- |
| U1 | The bottom bar takes 80 of 360 dp on a phone in landscape, and is stretched across a tablet | Pictures at 780 × 360 and 840 × 1100 dp |
| U2 | Names in the bottom bar are cut ("কুর…") when Android's letters are at 200 % | Picture at 320 dp width |
| U3 | At 200 % the top of Today fills the first screen | Same picture. It scrolls and nothing is lost |

## Known limits, not defects

- **Daily app limit**: use that began before midnight counts only from the next opening.
- **Standard lock mode** looks once per second which app is in front, while the screen is on. That costs some battery; how much has not been measured on a phone. The reliable mode (F-Droid release) waits for Android's events instead.
- **Reminders in deep sleep**: Android allows one waking alarm in [about nine minutes](https://developer.android.com/training/monitoring-device-state/doze-standby), so "5 minutes before" and the prayer time itself can move closer together.
- **Backup** writes the database in one step and then the settings files. If the phone is switched off in between, the settings can be old; the user's file is untouched and can be restored again.
- **Hijri date** changes at midnight, not at Maghrib.
- **A reading session across midnight** does not count the ayahs already on screen for the new day.

## Security and privacy

- No internet permission, no analytics, no accounts. `ManifestPrivacyTest` and a check of the finished release guard this.
- Only `MainActivity` can be opened by other apps. All pending intents are immutable. The accessibility service (F-Droid release only) reads the name of the app in front and never the screen.
- `allowBackup` is off, so Android does not copy the data to a cloud.
- The place is rounded to about one kilometre, and never read in the background.
- The database and the backup file are not encrypted by the app. Android encrypts the phone's storage; the backup screen tells the user to keep the file safe. An encrypted backup is proposed in [PRODUCT_GAP_ANALYSIS.md](PRODUCT_GAP_ANALYSIS.md).

## Documentation

`CLAUDE.md` names WorkManager as part of the app. The app uses one Android alarm instead and has no such dependency. The rules in that file belong to the owner, so it was left unchanged; a correction is on the [roadmap](IMPLEMENTATION_ROADMAP.md).

## Not covered

A real phone, TalkBack, GPS, compass, real alarm timing, battery use and the behaviour of the lock on phones of different makers. This environment has no emulator.
