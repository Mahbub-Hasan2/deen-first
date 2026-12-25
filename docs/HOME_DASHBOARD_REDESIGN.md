# Today

`ui/today/TodayScreen.kt`, `FocusPanel.kt`, `TodayParts.kt`, `Sky.kt`.

## Order

| Part | What it says | Leads to |
| --- | --- | --- |
| Sky | Greeting, both dates, the next prayer with time left under the way of the sun, sunrise, place | Prayer times, calendar, Qibla, Settings |
| Prayers | The five in one card: name, time, and what the user wrote down; the method, "Calculated" | Salah record, prayer times |
| Ramadan | Only here while the month lasts: Suhoor, Iftar, time left | Ramadan |
| Today's goals | How many are done, one step for each | |
| Quran | Last place, today's share, the one filled button; smaller when today's share is read | Reader |
| Before your apps | Open goals that the lock asks for | Counter, plan |
| Also today | The other open goals | Counter |
| Done | What is finished, smaller | |
| Deen Focus | One quiet row: what the lock does now, what is next | App lock |
| Ramadan | One quiet row in the same group, in the two months before | Ramadan |
| More in Deen First | Four features; "Show all" opens a page with everything, by subject (`MoreScreen`) | Each feature |

## Decisions

- **The time of a prayer and its mark stand in one place.** They were in two rows of five before. The card always speaks of one day: between midnight and Fajr both the times and the marks are those of the day before, with its date, because Isha is prayed after midnight too. The next Fajr stands above it.
- **The way of the sun is real.** It rises at sunrise and sets at Maghrib, and its light goes as fast as the clock (`DayPart.sunAt`). Fajr and Isha lie on the horizon outside it. It is one line and not a picture of a building.
- **The Quran has the only deep card below the sky.** When today's share is read it becomes small and white.
- **Nothing is marked by the app.** A prayer without a mark is "not recorded".
- **The invitation to Deen Focus can be put aside** with "Not now". It then stands on the page behind "Show all".
- **What is done takes less room.** Finished goals move to their own part, and the Quran card becomes small.
- **Adhkar stand once.** They are goals on the list, and their row has the way to the passages. The card that said the same again is gone. Without them on the list, the passages are under "Duas from the Quran".
- **Deen Focus stands below the goals.** The goals that come before the apps keep their own heading above it. When a permission is missing, the row says that nothing is held back.
- **After Isha the way of the sun is a quiet line.**
- **No invented progress.** Someone who has not read sees how to begin, not a sura. A bar appears when there is something to show.
- **Removed:** the row for the lock at the end, the door beside the number of goals (the door now stands for the lock only), and the second form of the reading goal.
- Reading aloud, learning and an audio centre are not listed, because they do not exist.
