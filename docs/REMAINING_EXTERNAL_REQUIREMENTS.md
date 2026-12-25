# What still has to come from outside

Everything that code can do is done. The rest needs a person, a permission or a phone.

## 1. Morning and evening adhkar, and duas from the hadith

| Question | Answer |
|---|---|
| What is missing? | Arabic texts from the hadith, Bengali translation, Bengali pronunciation, repetitions, and a review |
| Why is it pending? | No collection with a clear permission was found, and the project does not write religious texts itself |
| Can code solve it? | No. The page, the states, the checks and the list of references are ready |
| External source? | Yes: a printed or digital edition whose publisher agrees |
| Licence? | Yes: written permission to redistribute text and translation in a free, GPL-licensed app without advertising |
| Qualified scholar? | **Yes** |
| Next step | Send `content/review/morning-evening-hadith.tsv` to a scholar (for example from a recognised madrasa or an Islamic studies faculty) and ask which collection they recommend. Then ask its publisher for permission |

## 2. The passages on "Duas from the Quran"

| Question | Answer |
|---|---|
| What is missing? | A scholar's yes to the choice of the 39 passages, and to the times given for 8 of them |
| Why is it pending? | Nobody qualified has looked at it. The app says so on the page |
| Can code solve it? | No |
| External source? Licence? | No. The text is the Quran text the app already holds |
| Qualified scholar? | **Yes** |
| Next step | Give the same scholar `content/assets/dua/passages.tsv`; record the answer as described in [ISLAMIC_CONTENT_VERIFICATION.md](ISLAMIC_CONTENT_VERIFICATION.md) |

## 3. An adhan recording in the app

| Question | Answer |
|---|---|
| What is missing? | A recording that may be given to everyone with the app |
| Why is it pending? | No recording with a documented licence was found |
| Can code solve it? | Playing, pausing, volume, choice, Fajr and prayer times work already, with recordings the user adds |
| External source? | Yes: one recording, better a second one for Fajr |
| Licence? | **Yes**, written: "I, *name*, recited this adhan and allow it to be used, copied and redistributed under CC BY 4.0" (or CC0), with date and signature |
| Qualified scholar? | Not for the licence. Someone who knows the adhan should listen to it once |
| Next step | Ask a muezzin you know to record it in a quiet room (OGG or MP3, mono, about 3 minutes, below 3 MB) and to sign the sentence above |

## 4. Spelling of the Bengali sura names

| Question | Answer |
|---|---|
| What is missing? | A look at the spelling by someone who knows; it is not uniform |
| Why is it pending? | The list comes from volunteers (Wikidata). It was not changed, because no better spelling could be proved |
| Can code solve it? | The import and all checks are ready |
| External source? Licence? | Only for another list, for example that of the Islamic Foundation Bangladesh: then written permission |
| Qualified scholar? | Helpful, not required |
| Next step | Read `content/assets/names/suras.bn.tsv`, or ask the Islamic Foundation for its list. See [content/names/README.md](../content/names/README.md) |

## 5. Damaged letters in the Bengali translation

| Question | Answer |
|---|---|
| What is missing? | A corrected file; 17 ayahs hold a broken letter |
| Why is it pending? | A translation is never changed by this project |
| Can code solve it? | No |
| External source? Licence? | Yes, from Tanzil, under the same terms |
| Qualified scholar? | No |
| Next step | Report the 17 places (listed in ISLAMIC_CONTENT_VERIFICATION.md) to Tanzil |

## 6. Checks on a real phone

| Question | Answer |
|---|---|
| What is missing? | The adhan at a real prayer time with the screen off, on Android 14 to 17 and on phones that save battery strictly; TalkBack on the new pages; saving and restoring a protected backup |
| Why is it pending? | There is no phone and no emulator where this was built |
| Can code solve it? | No |
| External source? Licence? Scholar? | No |
| Next step | Install the test version, add a recording, allow exact alarms, and wait for one prayer |

## 7. Official timetables and announced Hijri dates

| Question | Answer |
|---|---|
| What is missing? | Official timetables (Qatar, Bangladesh and others), and an official source of announced months that a program can read |
| Why is it pending? | No official source with clear terms was confirmed. Announced months are read by the app, but the file is kept by hand |
| Can code solve it? | Times are calculated and called so. The user can set the first day of a month and minutes per prayer |
| External source? Licence? | Yes: a file or interface of the authority itself, with written terms of reuse |
| Qualified scholar? | No |
| Next step | Ask the ministry in Qatar and the Islamic Foundation for their timetable as a file and for permission. See [ONLINE_OFFLINE_SYNC_ARCHITECTURE.md](ONLINE_OFFLINE_SYNC_ARCHITECTURE.md) |

## 8. This year's printed timetables

| Question | Answer |
|---|---|
| What is missing? | A comparison for Doha and Dhaka with the timetables of 2027. In Doha the ministry's Maghrib was 2 minutes later than the calculation on 25 December 2026; more days are needed to know whether that always holds |
| Can code solve it? | No; photographs or a file of the timetable are enough |
| Next step | Send a few days of each month; differences are then added to the tests |

## 9. Quran search by topic

| Question | Answer |
|---|---|
| What is missing? | A list that says which ayahs belong to a topic, such as patience or parents |
| Can code solve it? | The search is ready to take one more kind of result. Until then it finds words in the Arabic text and the translations |
| External source? Licence? | Yes: a list whose authors are named, with terms that allow its use in a free app |
| Qualified scholar? | Yes, for the choice of the list |
| Next step | Name a list, or a scholar who can recommend one |
