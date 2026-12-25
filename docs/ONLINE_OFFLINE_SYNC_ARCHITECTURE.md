# Online and offline

The app calculates everything on the phone and works without internet. Since 25 December 2026, by the founder's decision, it also reads one small public file when there is internet.

## Why it is needed

A Hijri month begins with the sighting of the moon. That cannot be calculated. Rajab 1448 began on [11 December 2026 in Bangladesh](https://www.tbsnews.net/bangladesh/rajab-moon-sighted-shab-e-meraj-5-january-1629666); the calculation has 10 December.

## How it works

| Step | |
|---|---|
| File | [`content/assets/updates/v1.json`](../content/assets/updates/v1.json) in this repository; a copy comes with the app |
| When | About once a day, when Android reports a connection (`JobScheduler`), or when the app is opened. After a failure not again for an hour. "Check now" in Settings |
| What is sent | A plain request, the same from every phone. No place, no country, no identifier |
| Check | Format, dates, and every row by itself: a month at most 2 days from the calculated one, a prayer at most 10 minutes. An older or damaged file changes nothing |
| Without internet | The last good file, otherwise the copy in the app, otherwise the calculation |
| Off | A switch in Settings. The app then does not connect |

## What comes first

- **First day of a month:** what the user entered, then the announcement for the country of their place, then the calculation. The page of the calendar names the source and the day it was read.
- **Prayer times:** the user's own minutes, then a published difference for the country and method, then the calculation. A difference is shown under "Based on" and can be turned off.

Without a place, the country is that of the phone's time zone, as for the method.

## Limits

- The file is only as new as its last change on `main`. No authority offers its announcements in a form that a program can read, so they are looked up in the days when a month can begin, and entered with a link. Until then the month is calculated.
- It has Rajab 1448 for Bangladesh, Pakistan, Saudi Arabia and Qatar. Three were read in the press; Qatar's from the date on the ministry's page.
- `times` is empty. For Qatar one day was compared, which is not enough to change everybody's Iftar ([QATAR_PRAYER_PROFILE.md](QATAR_PRAYER_PROFILE.md)).
- Ready-made sources were tried on 25 December 2026 and not used:
  - AlAdhan's calendar "HJCoSA", described as adjusted after sightings, gave the same first day as the plain Umm al-Qura calendar for all 60 months of 1444 to 1448. It has nothing for Bangladesh.
  - [HilalMonths](https://github.com/AbdullahM0hamed/HilalMonths) collects real announcements, but its last month for Bangladesh was June 2025 and for Pakistan and Saudi Arabia June 2026, and it has no licence.
- No official timetable is downloaded: none was found that may be reused for the main countries. General services such as AlAdhan calculate, as the app does.
