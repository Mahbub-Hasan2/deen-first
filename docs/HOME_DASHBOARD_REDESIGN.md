# Today

`ui/today/TodayScreen.kt`, `FocusPanel.kt`, `TodayParts.kt`, `Sky.kt`.

## Order

| Part | What it says | Leads to |
| --- | --- | --- |
| Sky | Greeting, both dates, place, next prayer with time left, the five times, sunrise apart, the method, "Calculated" | Prayer times, calendar, Qibla, Settings |
| Salah | The five prayers with what the user wrote down | Salah record |
| Ramadan | Only here while the month lasts: Suhoor, Iftar, time left | Ramadan |
| Deen Focus | What the lock does now, what is next | App lock |
| Today's goals | How many are done | |
| Quran | Last place, today's share, the one filled button | Reader |
| Before your apps | Open goals that the lock asks for | Counter, plan |
| Also today | The other open goals | Counter |
| Done | What is finished, smaller | |
| Adhkar | Morning and evening, as the user noted them | Passages from the Quran |
| Ramadan | One quiet row in the two months before | Ramadan |
| More in Deen First | Four features, "Show all" for the rest | Each feature |

## Decisions

- **The Salah record stays apart from the prayer panel.** Between midnight and Fajr it still shows the day before, because Isha is prayed after midnight too.
- **Nothing is marked by the app.** A prayer or Adhkar without a mark is "not recorded", "open today" or "not on your list".
- **The invitation to Deen Focus can be put aside** with "Not now". It then stands under "More in Deen First".
- **No invented progress.** Someone who has not read sees how to begin, not a sura. A bar appears when there is something to show.
- **Removed:** the row for the lock at the end, the door beside the number of goals (the door now stands for the lock only), and the second form of the reading goal.
- Reading aloud, learning and an audio centre are not listed, because they do not exist.
