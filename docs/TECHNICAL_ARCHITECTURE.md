# Technical architecture

About 13,400 lines of Kotlin in one module, `app`. Jetpack Compose and Material 3, Room, DataStore, Navigation Compose, and the Adhan library for prayer times. Android 8 (API 26) and later.

## Layers

| Package | Task |
| --- | --- |
| `content` | Reads the bundled Quran text, translations, page lines and cities. Never writes |
| `domain` | Rules in plain Kotlin without Android: Khatm, goals, lock, prayer times, Qibla, reminders, Hijri |
| `data` | Repositories over Room and DataStore, backup, waiting rule changes |
| `lock`, `reminders`, `widget` | The parts that Android starts by itself |
| `ui` | Compose screens, one package per area; shared parts in `ui/components`, colours and type in `ui/theme` |

`DeenFirstApp` creates every repository once and hands it on. There is no injection framework.

## Releases

`fdroid` and `play` differ in one thing: the accessibility service of the reliable lock mode is only in `fdroid`. Both are shrunk by R8 and about 5.2 MB.

## Stored data

- **Room** `UserDatabase`, version 7: Amal and their counts (with what does not count for the lock), ayahs read, reading time, Khatm, commitments, lock events, pauses, day results, Salah record, fasting record, opened suras. Schemas are in `app/schemas`; every migration from 1 to 7 has a test. New versions add a migration and never drop data.
- **DataStore**, six files: `goals`, `reader`, `settings`, `prayer`, `reminders`, `lock`.
- **Files**: adhan recordings the user added, in `files/adhan`. They are not in a backup.
- **Backup**: one JSON file, format 2, or format 3 when protected with a password (`BackupCrypto`: AES-256-GCM, PBKDF2-HMAC-SHA256), from an own list of tables, columns and types (`BackupRepository`). A file is read and checked completely before anything changes. The momentary state of the lock is left out. New columns and keys must be added to those lists.

## One alarm

`ReminderScheduler` keeps exactly one alarm for whatever comes first: the next reminder, a rule change whose waiting time is over, or the next redraw of the widget. It is set again after a restart, an update, a change of clock or time zone, and whenever the app comes to the front. There are no periodic jobs. At a prayer time the alarm may start `AdhanService`, a foreground service of the type `mediaPlayback` that ends with the recording.

## App lock

1. `LockMonitorService` (standard) looks once per second at Android's usage data while the screen is on, or `LockAccessibilityService` (reliable mode) receives the name of the app in front.
2. `LockRules` decides, from the settings, the goals of the day, limits and focus times.
3. `GateActivity` is shown in front of the app.
4. `SafeApps` removes phone, SMS, settings and launcher before any rule is looked at.

In Balanced and Strict, a change that makes the lock softer waits (`RuleChanges`). The app never loosens a rule by itself.

## Quran content

The files in `content/assets` have checksums in `content/SHA256SUMS`, and tests compare them. Text and translations are never changed; only the drawing leaves out one kind of space (`QuranDisplay.kt`).

## Navigation

Four tabs (Today, Quran, Amal, Progress); everything else is a page above them. Routes are in `ui/DeenFirstRoot.kt`.

## Tests

JUnit for the rules, Robolectric for storage, Android parts and drawing. Guard tests hold the promises: permissions, no network library, the same strings in all languages, contrast of colours, checksums.
