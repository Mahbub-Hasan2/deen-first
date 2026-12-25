# Today

`ui/today/TodayScreen.kt`, `FocusPanel.kt`, `TodayParts.kt`, `Sky.kt`.

## Order

| Part | What it says | Leads to |
| --- | --- | --- |
| Sky | Greeting, both dates, place, next prayer with time left, the five times, sunrise apart, the method, "Calculated" | Prayer times, calendar, Qibla, Settings |
| Salah | The five prayers with what the user wrote down; one row when all five are noted | Salah record |
| Ramadan | Only here while the month lasts: Suhoor, Iftar, time left | Ramadan |
| Today's goals | How many are done | |
| Quran | Last place, today's share, the one filled button; smaller when today's share is read | Reader |
| Before your apps | Open goals that the lock asks for | Counter, plan |
| Also today | The other open goals | Counter |
| Done | What is finished, smaller | |
| Deen Focus | One row: what the lock does now, what is next | App lock |
| Ramadan | One quiet row in the two months before | Ramadan |
| More in Deen First | Four features; "Show all" opens a page with everything, by subject (`MoreScreen`) | Each feature |

## Decisions

- **The Salah record stays apart from the prayer panel.** Between midnight and Fajr it still shows the day before, because Isha is prayed after midnight too.
- **Nothing is marked by the app.** A prayer without a mark is "not recorded".
- **The invitation to Deen Focus can be put aside** with "Not now". It then stands on the page behind "Show all".
- **What is done takes less room.** The Salah card becomes one row, but five seconds after the last mark, so that a wrong touch can be taken back where it was made. Later it can be changed on the record.
- **Adhkar stand once.** They are goals on the list, and their row has the way to the passages. The card that said the same again is gone. Without them on the list, the passages are under "Duas from the Quran".
- **Deen Focus stands below the goals.** The goals that come before the apps keep their own heading above it. When a permission is missing, the row says that nothing is held back.
- **After Isha the way of the day is a quiet line.** The light is on the next Fajr above it. Sunrise is named at its place on the way.
- **No invented progress.** Someone who has not read sees how to begin, not a sura. A bar appears when there is something to show.
- **Removed:** the row for the lock at the end, the door beside the number of goals (the door now stands for the lock only), and the second form of the reading goal.
- Reading aloud, learning and an audio centre are not listed, because they do not exist.
