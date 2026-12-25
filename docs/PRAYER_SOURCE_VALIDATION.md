# Checking the sources

Calculation compared with published times. Difference in minutes, largest of the six times.

| Country | Source | Days | Largest difference |
|---|---|---|---|
| Qatar | islam.gov.qa, 25 December 2026 | 1 | 2 |
| Qatar | islam.gov.qa, 2016 | 12 | 1 |
| Saudi Arabia | ummulqura.org.sa, 2016 | 12 | 1 |
| United Arab Emirates | awqaf.gov.ae, 2026 | 5 | 2 |
| Kuwait | Kuwait timetable, 2016 | 12 | 2 |
| Türkiye | Diyanet, 2019 | 12 | 2 |
| Singapore | muis.gov.sg, 2020 | 12 | 1 |
| Malaysia | JAKIM, 2026 | 12 | 1 |
| Indonesia | Kemenag, 2026 | 12 | 1 |
| United Kingdom | moonsighting.com, 2016 (not a state authority) | 12 | 1 |
| Bangladesh | Islamic Foundation, 9 February 2027, as reported by the press | 1 | 2 (Fajr and Maghrib only) |

Qatar 2026 was read on the ministry's page. The others, except Bangladesh, were collected by the Adhan project. For the other countries with a profile, nothing was compared; the app then only says that it starts with this method.

## Six places

25 December 2026, the app's starting method for each place:

| Place | Method found | Checked against |
|---|---|---|
| Doha, Al Rayyan, Al Wakrah | Qatar | AlAdhan: equal. Ministry (Doha only): see [QATAR_PRAYER_PROFILE.md](QATAR_PRAYER_PROFILE.md) |
| Dhaka | Karachi, Hanafi Asr | Press, one day |
| London | Moonsighting Committee | 12 days of 2016 |
| New York | ISNA | Order of times and summer time only |

## Tests

| What | Test |
|---|---|
| Statements about comparisons are true | `whatTheAppSaysAboutAComparisonIsTrue` |
| Profile found from coordinates | `coordinatesFindTheProfileOfTheirRegion` |
| Chosen method stays; restore; Suhoor by the same method | `aChosenMethodStaysAfterAMoveUntilTheUserRestores` |
| Unknown region gets no claim | `anUnknownCountryGetsNoRegionalClaim`, `aPlaceWithoutACountryIsNotGivenThePhonesCountry` |
| Qatar against Umm al-Qura, every day of 2026 | `qatarHasItsOwnMethodAndUmmAlQuraStaysAChoice` |

Not testable, because it does not exist: synchronisation, cache, fallback from online to offline.

No accuracy of 100 % is claimed. The local mosque or authority comes first.
