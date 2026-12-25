# Prayer times: how accurate they are

Branch `feature/prayer-ramadan-accuracy`, December 2026. **No time in this app is claimed to be 100 % accurate.** The mosque or authority where the user lives comes first; the app says so on the page.

## Result

The calculation itself was not the problem. It agrees within 2 minutes with 102 days that authorities have published. The causes of wrong times lie in what it is told: the place, the method, and the usual minutes of a country.

| Compared with | Days | Largest difference |
|---|---|---|
| Doha, islam.gov.qa (2016) | 12 | Asr 1 minute on 2 days; all other times equal |
| Doha, islam.gov.qa (25 December 2026) | 1 | Maghrib and Isha 2 minutes earlier than published, Fajr 1 later. See [QATAR_PRAYER_PROFILE.md](QATAR_PRAYER_PROFILE.md) |
| Makkah, Umm al-Qura | 12 | Asr 1 minute on 2 days; all other times equal |
| London, Moonsighting Committee | 12 | Asr 1 minute on 2 days; all other times equal |
| Singapore, MUIS | 12 | 1 minute |
| Jakarta, Kemenag; Melaka, JAKIM | 24 | 1 minute, never early (sunrise never late) |
| Kuwait | 12 | 2 minutes |
| Ankara, Diyanet | 12 | 2 minutes |
| Dubai | 5 | Asr 2 minutes later than published, the others 1 |

The tables are in `app/src/test/resources/published-prayer-times.csv`, most of them collected by the Adhan project; `agreesWithPublishedTimetables` fails if any time moves by more than 2 minutes. They are not this year's timetables: except for Jakarta and Melaka they are from earlier years.

**Dhaka.** The times of the Islamic Foundation for 9 February 2027, as [reported in the press](https://www.dhakatribune.com/bangladesh/427792/islamic-foundation-publishes-sehri-iftar-timings): Suhoor ends 5:18, Fajr 5:21, Iftar 5:52. The app calculates Fajr 5:19 and Maghrib 5:50 (Karachi method). The announced Fajr and Iftar are 2 minutes later. The likely cause is a margin that the Foundation adds; its own document could not be opened here, so this is not confirmed. No offset was built in: who follows the Foundation can enter it, and it stays visible.

## Causes of wrong times, and what was done

| Cause | Before | Now |
|---|---|---|
| A method chosen in one country stays after a move to another | Silent | The page says that the chosen method is not the usual one here. Nothing is switched by itself |
| The place is still the old one | A note when the clocks differ; "Follow my place" is off until chosen | Unchanged; also said on the Ramadan page |
| The user's own minutes are forgotten later | Only the changed time was shown | Every changed time says so, and calculated and shown time stand side by side |
| Long twilight far north or south | One fixed rule | A choice of three rules, from 45° on |

## How a time is made

- Library: [Adhan](https://github.com/batoulapps/adhan-kotlin) (MIT). 19 methods, among them the Muslim World League, Umm al-Qura, Egypt, Karachi, ISNA and Qatar; Asr standard or Hanafi.
- Input: latitude and longitude to two decimals (about 1 km, a few seconds of time), the date and the time zone **of the place**, with its summer time.
- Times are rounded to the minute by the library.
- Some methods contain fixed minutes of their authority (for example Türkiye, Jordan, Morocco, Malaysia, Indonesia). They belong to the method and are written in `domain/PrayerTimes.kt`.
- Where the sun does not rise or set, the app shows no time and says why.
- Sunrise is drawn apart from the five prayers.

## Online and offline

Every time is calculated on the phone, and the page says that. A published difference can come from the internet and is then shown; there is none yet. See [ONLINE_OFFLINE_SYNC_ARCHITECTURE.md](ONLINE_OFFLINE_SYNC_ARCHITECTURE.md).

## What is left

- A comparison with whole timetables of Qatar and Bangladesh, by someone who has them. For Qatar this is important: on the one day of 2026 that was read, the ministry's Maghrib was 2 minutes later.
- In the comparison with Dubai, Asr is 2 minutes later than published; the reason is not known.
