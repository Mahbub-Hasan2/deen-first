# Today

`ui/today/TodayScreen.kt`, `TodaySky.kt`, `SkyArt.kt`, `PrayerRow.kt`, `TodayGoals.kt`, `TodayTiles.kt`, `TodayParts.kt`. Drawn in `design/today-v3/`.

## Order

| Part | What it says | Leads to |
| --- | --- | --- |
| Greeting | Both dates | Calendar, Qibla, Settings |
| Sky with the arch | Next prayer with time left | Prayer times |
| The five prayers | Their times and what the user noted | The sheet of a prayer |
| Place and method | "Calculated"; before sunrise also when the sun rises | Prayer times |
| Ramadan | Only here while the month lasts: Suhoor, Iftar, time left | Ramadan |
| Today's goals | One card in the user's order, how many are done, "Add" | Amal |
| Below them | The chosen goal and its one action; its words open everything else | Reader, counter, plan |
| App lock | What the lock does now | App lock |
| Ramadan | From sixty days before, and on the first two days of Shawwal | Ramadan |
| Four shortcuts | Duas, tasbih, calendar, "More" for the rest | Each feature |

## Decisions

- **The marks stand below the arch, and still are only the user's notes.** Between midnight and Fajr they show the times and marks of the day before, because Isha is prayed after midnight too, and says so.
- **Nothing is marked by the app.** A prayer or Adhkar without a mark is "not recorded", "open today" or "not on your list".
- **The tile of the app lock is always there** and cannot be put aside. While the lock is off it says "Set up" and nothing more.
- **No invented progress.** Someone who has not read sees how to begin, not a sura. A bar appears when there is something to show.
- **Removed:** the row for the lock at the end, the door beside the number of goals, and the second form of the reading goal.
- Reading aloud, learning and an audio centre are not listed, because they do not exist.
