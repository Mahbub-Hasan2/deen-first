# What still has to come from outside

Everything that code can do is done. The rest needs a person, a permission or a phone.

## 1. A scholar's review of the duas and adhkar

| Question | Answer |
|---|---|
| What is missing? | A scholar's yes to the 37 hadiths and 23 passages of the Quran: the choice, the times, the headings, and which words are marked for reciting |
| Why is it pending? | Nobody qualified has looked at it. The app says so on the page and beside every entry |
| Can code solve it? | No |
| External source? Licence? | No. The texts come unchanged from HadeethEnc.com and Tanzil |
| Qualified scholar? | **Yes** |
| Next step | Give a scholar `content/assets/dua/hadith.tsv` and `passages.tsv`; record the answer as described in [ISLAMIC_CONTENT_VERIFICATION.md](ISLAMIC_CONTENT_VERIFICATION.md) |

## 2. Faults to report to HadeethEnc.com

| Question | Answer |
|---|---|
| What is missing? | Four small faults in the texts, listed in ISLAMIC_CONTENT_VERIFICATION.md. The terms ask to tell the publisher |
| Can code solve it? | No, the texts are never changed here |
| Next step | Write to HadeethEnc.com; after a new version run `content/hadith/build_hadith.py` again |

## 3. An adhan recording in the app

| Question | Answer |
|---|---|
| What is missing? | A clear recording with a documented free licence. Until then the user adds one from the phone |
| Best candidate | ["The Adhan" by Aaqib Azeez](https://commons.wikimedia.org/wiki/File:The_Adhan_-_Muslim_Call_to_Prayer_-_Aaqib_Azeez.mp3), Wikimedia Commons, CC0; the uploader writes on the talk page to be the reciter. The sound was not checked yet. It is not said to have the words of Fajr |
| Can code solve it? | No |
| Next step | Get the file, listen to it, then add it with its checksum and licence |

## 4. Spelling of the Bengali sura names

| Question | Answer |
|---|---|
| What is missing? | A look at the spelling by someone who knows. It agrees with the Bengali Wikipedia, which is not uniform either |
| Why is it pending? | The list comes from volunteers (Wikidata). Ten spellings were corrected after the Bengali Wikipedia on 26 December 2026 |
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
