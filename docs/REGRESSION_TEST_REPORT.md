# Regression tests

| Check | Result |
| --- | --- |
| Unit and Robolectric tests, `fdroid` | 313 run, 0 failed |
| The same, `play` | 313 run, 0 failed |
| Lint, both | 0 errors; 17 and 16 warnings |
| Releases, both | Build |
| Permissions | The same as before |
| Database | Version 6, unchanged |

## Found and fixed by testing

- The new setting was not known to the backup, so a backup could not have been restored. `everySettingSurvivesABackup` found it.
- Marks on Today said that the lock asks for the reading goal while a serious Khatm plan had taken its place.
- "Show all" was cut off at the bottom by an animation of its size. The animation was removed.
- See also the list in [ACCESSIBILITY_AND_LOCALIZATION_REPORT.md](ACCESSIBILITY_AND_LOCALIZATION_REPORT.md).

## Looked at

Drawn from the real code and inspected: Today (first use, in use, lock open, lock done, lock without permission; Bengali, English, Arabic; light, dark; 320 and 360 dp; letters at 160 %), the lock page in all three languages, Quran tab, Amal, prayer times, Progress, Salah record, duas, Qibla, calendar, Ramadan, fasting, Settings, reminders, Khatm plan, the reader, About, the first step and the screen before an app. Three touches were tried: showing all features, putting the invitation aside, and switching a goal on the lock page.

## Not tested

Today during Ramadan was not drawn in its new place near the top; the panel itself is unchanged.

Real blocking of apps, alarms, sensors, TalkBack and the feel of movement need a phone. The code behind the first three was not changed.
