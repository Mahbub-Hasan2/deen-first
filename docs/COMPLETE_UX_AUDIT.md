# UX audit before the redesign

State of `main` at `6872740`, December 2026. Every screen below was drawn from the real code with test data (native rendering in Robolectric) and looked at. The three home screenshots that the brief mentions were not attached, so the app's own renders were used.

The list of features with their tests is in [FEATURE_INVENTORY.md](FEATURE_INVENTORY.md); it is not repeated here. The six classes: working well, needs UX improvement, partial, broken, missing, not applicable.

## Screens

| Screen | How it is reached | Class | What was found |
| --- | --- | --- | --- |
| Today | Tab | Needs UX improvement | Equal white cards one below the other. Today's goals below the fold. Ramadan loud 45 days ahead. The app lock only a row at the very end |
| Quran | Tab | Working well | Clear order. The panel for the last place had an icon where the sura could have been |
| Reader, search, history | Quran | Working well | |
| Amal | Tab | Needs UX improvement | Only for setting up: it did not show what had been done today |
| Progress | Tab | Working well | Two questions, two pages |
| Prayer times | Today, Settings | Needs UX improvement | Correct and complete, but a plain table |
| Salah record | Today, Prayer, Progress | Working well | |
| App lock | Settings, end of Today | Needs UX improvement | See below |
| The screen before an app | Opening a chosen app | Working well | |
| Qibla | Icon on Today, Prayer | Working well, hard to find | The icon has no words |
| Hijri calendar, fasting record | Date on Today, Progress, Ramadan | Working well, hard to find | |
| Ramadan | Today, Prayer | Working well | |
| Duas from the Quran | Amal | Working well, hard to find | Adhkar from the hadith are missing: they need permission and a scholar |
| Counter (tasbih) | A counter Amal | Working well, hard to find | |
| Reminders, adhan | Settings | Working well | The app has no recording of its own |
| Settings, backup, about, privacy | Icon on Today | Working well | |
| First steps | First start | Working well | Short, can be skipped |

Missing: Quran audio, learning, an audio centre. They need licensed or reviewed content and are not shown anywhere as if they existed.

## The app lock

1. Someone who does not know the lock hardly finds it.
2. Its page did not say whether it works at this moment.
3. It did not say **which goals** come first. They were set in three other places: the Quran goal, each Amal and the Khatm plan.
4. The lock marks on Today were also shown while a permission was missing and nothing was held back.
5. The rules were in one long paragraph.

## Inconsistencies

- The row for the reading goal on Today and the panel on the Quran tab said the same thing in two forms.
- The same white card was used for a status, a list, an invitation and a season.
- The lock mark on the reading goal did not follow the lock's own rule for a serious Khatm plan.
