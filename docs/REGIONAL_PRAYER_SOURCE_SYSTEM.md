# Where prayer times come from, by region

One engine calculates everything: `domain/PrayerTimes.kt`. A **profile** (`domain/PrayerProfile.kt`) only says with which method it starts in a country.

## Four kinds of source

| Kind | In the app |
|---|---|
| Official timetable | None. No authority was found whose data may be reused and that covers the main countries |
| Method of calculation | 21, with their angles, minutes and fixed minutes shown in words |
| Service of others (AlAdhan and the like) | None. Used once, by hand, to check the calculation |
| Calculation on the phone | Everything that is shown, and called so |

## A profile

| Field | Where |
|---|---|
| Country | `RegionalProfile.country`, 40 countries |
| Method, Fajr angle, Isha angle or minutes, fixed minutes | `CalculationMethod` |
| Asr rule | `RegionalProfile.asr` |
| Time zone | That of the place, from the list of cities; rules from Android |
| Source, year, days compared, largest difference | `RegionalProfile.check`, for 10 countries. A test compares these statements with the data |
| Last comparison | `RegionalProfile.CHECKED` |

Regions inside a country are not told apart; no country in the list was found to need it.

## How it is chosen

1. The place comes from a city, coordinates, or one approximate reading that the user asks for. Refusing the permission blocks nothing.
2. The nearest listed town gives country and time zone. More than 500 km from any, there is no country and no regional claim.
3. A country with a profile starts with its method. Any other starts with the Muslim World League, and the app says that it knows no usual method there.
4. A method or Asr rule the user chose stays, also after a journey. When it is not the usual one of the country, Today and the prayer page say so once and offer both answers: take the usual one, or keep mine. Nothing changes by itself.

## What the user sees

- **Based on**, below the times: method, "calculated on this phone, not an official timetable", Asr rule, place with coordinates, time zone, day, own minutes.
- **Why these times?** The rule of the method, what it was compared with, and why other apps can differ.
- **Change** opens the settings: place, method, Asr, short nights, minutes, comparison, and "Restore the usual settings", which asks first.
- **Asr**: both rules with their time of today, so that the right one can be recognised by the mosque's time.
- **Published difference**: where a published timetable differed, its minutes can be taken over with one tap; how little was measured is said there.
- **Compare methods**: today's six times by two methods, both really calculated, with the difference.

Ramadan, Suhoor, Iftar and all reminders read the same settings. The Ramadan page names the method; minutes of care are shown apart.

## Online

Not built. The app has no internet permission; changing that is the owner's decision, and no reusable official source was confirmed. The plan and its limits: [ONLINE_OFFLINE_SYNC_ARCHITECTURE.md](ONLINE_OFFLINE_SYNC_ARCHITECTURE.md). As nothing is downloaded, there is no cache that could be stale and no "last updated"; the app shows the day it calculated for.
