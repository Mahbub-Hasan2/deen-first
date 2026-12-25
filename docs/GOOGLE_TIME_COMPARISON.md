# Why Google showed other times

A Google search for "qatar salah time" on 25 December 2026 showed "Qatar", "Based on: Umm al-Qura, Makkah", GMT+03:00. The page named **no city and no coordinates**. It is a case for comparison, not an official timetable.

| 25 December 2026 | Google, "Qatar" | App: middle of Qatar, Umm al-Qura | App: Doha, Umm al-Qura | App: Doha, Qatar method | Ministry's page, Doha |
|---|---|---|---|---|---|
| Fajr | 4:54 | 4:54 | 4:53 | 4:55 | 4:54 |
| Sunrise | 6:18 | 6:18 | 6:17 | 6:17 | 6:17 |
| Dhuhr | 11:35 | 11:35 | 11:34 | 11:34 | 11:34 |
| Asr | 2:33 | 2:33 | 2:31 | 2:31 | 2:31 |
| Maghrib | 4:52 | 4:52 | 4:51 | 4:51 | **4:53** |
| Isha | 6:22 | 6:22 | 6:21 | 6:21 | **6:23** |

"Middle of Qatar" is 25.354826, 51.183884, the point for Qatar in [Google's own list of countries](https://developers.google.com/public-data/docs/canonical/countries_csv). That Google uses this point here is a conclusion from the match, not something Google says. Other points about 35 km west of Doha give the same minutes.

## Where the difference comes from

| Possible cause | Finding |
|---|---|
| Coordinates | **Yes.** One point for the country, west of Doha: sunrise, Dhuhr, Maghrib and Isha 1 minute later, Asr 2 |
| Method | **Yes, at Fajr.** Umm al-Qura 18.5°, Qatar 18°: 2 minutes on this day |
| Time zone, date, local time | No. Both UTC+03:00 |
| Isha rule | No. Both 90 minutes after Maghrib, outside Ramadan |
| Asr rule | No. Both standard |
| Rounding, sunrise and sunset | No. All six times are equal once place and method are equal |
| Own minutes | None were set |

## If Asr alone is far off

Then the Asr rule differs. On 25 December 2026 in Doha the standard rule gives 2:31 and the Hanafi rule 3:15; no other time changes. Qatar's ministry and Google show the standard rule. Someone who set Hanafi sees Asr about 45 minutes after the published time.

## Google's list of methods

All seven are in the app: Umm al-Qura, Muslim World League, Egypt, ISNA, Leva Institute (Qum), Karachi and Tehran. Qum and Tehran were added on 25 December 2026. They have Maghrib by an angle after sunset, and agree with AlAdhan within a minute for Doha on that day.

Nothing in the calculation was changed to reach this. Pinned by `theTimesOfGoogleComeFromTheMiddleOfTheCountryAndUmmAlQura`.
