# Today

`ui/today/TodayScreen.kt`, `TodayDoor.kt`, `TodayGoals.kt`, `FocusPanel.kt`, `TodayParts.kt`. Drawn in `design/`, screens 01 to 07, 57, 63 and 64.

## Order

| Part | What it says | Leads to |
| --- | --- | --- |
| Greeting | Both dates | Calendar, Qibla, Settings |
| Door | Next prayer with time left, the five prayers with what the user noted, sunrise | Prayer times; the sheet of a prayer |
| Place and method | "Calculated", and by which method | Prayer times |
| Ramadan | Only here while the month lasts: Suhoor, Iftar, time left | Ramadan |
| Today's goals | Rings in the user's order, how many are done | |
| One bar | The chosen goal, its one action, and "more" | Reader, plan, counter |
| Deen Focus | What the lock does now, what is next | App lock |
| Adhkar | Morning and evening, as the user noted them | Passages from the Quran |
| Ramadan | One quiet row in the two months before | Ramadan |
| More in Deen First | Four features, "Show all" for the rest | Each feature |

## Decisions

- **The marks stand at the door, and still are only the user's notes.** Between midnight and Fajr the door shows the times and marks of the day before, because Isha is prayed after midnight too, and says so.
- **Nothing is marked by the app.** A prayer or Adhkar without a mark is "not recorded", "open today" or "not on your list".
- **The invitation to Deen Focus can be put aside** with the cross at its end. It then stands under "More in Deen First".
- **No invented progress.** Someone who has not read sees how to begin, not a sura. A bar appears when there is something to show.
- **Removed:** the row for the lock at the end, the door beside the number of goals, and the second form of the reading goal.
- Reading aloud, learning and an audio centre are not listed, because they do not exist.
