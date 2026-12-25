# Hijri dates

## What was wrong

The only correction was a shift of all months at once. But a country is not always the same number of days apart from the Umm al-Qura calendar: it differs from month to month. A shift that was right in one month made the next one wrong.

## Now

One engine, `domain/Hijri.kt` (`HijriCalendar`), serves Today, the calendar, the fasting record, Ramadan and the reminders.

| Part | How it works |
|---|---|
| Method | Umm al-Qura (the table in Android), as before; or the arithmetic calendar. The app never changes the choice |
| Announced first day | For the country of the place, from the file of updates or Google's holiday calendar, with its source ([how](ONLINE_OFFLINE_SYNC_ARCHITECTURE.md)) |
| First day of a month | The user enters the day announced where they live. It holds for that month only |
| The months beside it | Move only as far as needed for every month to keep 29 or 30 days |
| Shift of all months | Still there, for countries that are usually ahead or behind |
| Limits | A first day can be at most two days from the calculated one, and must fit the other entered months |

Each month says what it rests on: **calculated**, **calculated and moved by your changes**, **moved by an announcement for another month**, **announced** with the name of the source, or **set by you**.

## Limits

- The date changes at midnight, not at Maghrib.
- The arithmetic calendar covers the years 1300 to 1600; Umm al-Qura covers what Android's table holds.
- The Umm al-Qura isha in Ramadan (30 minutes later) follows the Umm al-Qura calendar itself, not the user's changes.
- The Islamic Foundation expects Ramadan 1448 on [9 February 2027](https://en.prothomalo.com/bangladesh/134qyzz16q); Umm al-Qura has 8 February. This is the kind of difference the user enters.

## Tests

`HijriCalendarTest` tries every possible first day of two months in a row, both methods and all shifts: each month has 29 or 30 days and each date belongs to exactly one month. The arithmetic calendar agrees with Android's own for 372 months.
