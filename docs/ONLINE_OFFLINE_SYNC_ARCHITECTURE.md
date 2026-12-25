# Online and offline

The app calculates everything on the phone and works without internet. Since 25 December 2026, by the founder's decision, it also reads two public files when there is internet.

## Why it is needed

A Hijri month begins with the sighting of the moon. That cannot be calculated. Rajab 1448 began on [11 December 2026 in Bangladesh](https://www.tbsnews.net/bangladesh/rajab-moon-sighted-shab-e-meraj-5-january-1629666); the calculation has 10 December.

## How it works

| Step | |
|---|---|
| Project's file | [`content/assets/updates/v1.json`](../content/assets/updates/v1.json) in this repository; a copy comes with the app |
| Holiday calendar | Google's public calendar of the country, for 23 countries. Kept up to date by others, so nobody has to enter anything here |
| When | About once a day, when Android reports a connection (`JobScheduler`), or when the app is opened. After a failure not again for an hour. "Check now" in Settings |
| What is sent | Two plain requests. The second names the country, nothing else. No place, no identifier, no account |
| Check | Format, dates, and every row by itself: a month at most 2 days from the calculated one, a prayer at most 10 minutes. An older or damaged file changes nothing. If one cannot be read, the other still is |
| Without internet | The last good file, otherwise the copy in the app, otherwise the calculation |
| Off | A switch in Settings. The app then does not connect |

## What comes first

- **First day of a month:** what the user entered, then an announcement in the project's file, then Google's calendar, both for the country of their place, then the calculation. The page of the calendar names the source and the day it was read.
- **Prayer times:** the user's own minutes, then a published difference for the country and method, then the calculation. A difference is shown under "Based on" and can be turned off.

Without a place, the country is that of the phone's time zone, as for the method.

## Google's holiday calendar

The calendar marks Islamic days as "tentative" and takes the word away around the sighting. The app reads the days without it and works out when the month began: the start of Ramadan, both Eids, 1 and 10 Muharram, and in Bangladesh and Pakistan also Shab-e-Meraj, Shab-e-Barat and Eid-e-Miladunnabi. A day counts from the evening before the month, if the calendar was changed since then, otherwise when the month is there.

Checked on 25 December 2026, for months since January 2025, against [HilalMonths](https://github.com/AbdullahM0hamed/HilalMonths), a separate collection of what the committees announced:

| Country | Months compared | Different |
|---|---|---|
| Pakistan | 13 | 0 |
| Saudi Arabia, Oman, Morocco, Sri Lanka | 8 each | 0 |
| Bangladesh | 6 | 0 |
| Jordan | 4 | 0 |
| Mauritania | 4 | 1, so it is left out |

The other 16 countries were read, but there was nothing to compare them with. Names that countries use for a day off on another date are not read, such as "Isra and Mi'raj" in Oman.

- It is not an authority. The app says "From Google Calendar, not an official announcement".
- Safar, the months from Rabi II to Jumada II and Dhu al-Qadah have no such day and stay calculated; in most countries also Rabi I, Rajab and Shaban.
- It can be late: some days were changed only a day after the month began.
- Google documents this address for subscribing to a calendar, not as a service with a promise. If it goes away, the app falls back to the rest.

## Limits

- The project's file is only as new as its last change on `main`. It is for corrections, and does not need regular care.
- That file has Rajab 1448 for Bangladesh, Pakistan, Saudi Arabia and Qatar. Three were read in the press; Qatar's from the date on the ministry's page.
- `times` is empty. For Qatar one day was compared, which is not enough to change everybody's Iftar ([QATAR_PRAYER_PROFILE.md](QATAR_PRAYER_PROFILE.md)).
- Ready-made sources were tried on 25 December 2026 and not used:
  - AlAdhan's calendar "HJCoSA", described as adjusted after sightings, gave the same first day as the plain Umm al-Qura calendar for all 60 months of 1444 to 1448. It has nothing for Bangladesh.
  - [HilalMonths](https://github.com/AbdullahM0hamed/HilalMonths) collects real announcements, but its last month for Bangladesh was June 2025 and for Pakistan and Saudi Arabia June 2026, and it has no licence.
- No official timetable is downloaded: none was found that may be reused for the main countries. General services such as AlAdhan calculate, as the app does.
