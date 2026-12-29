# content/

Bundled Quran content. **Never edit these files by hand.** Each file is stored exactly as downloaded from its source and is checked by SHA-256 (`SHA256SUMS`) in the unit tests on every build.

| File (under `assets/tanzil/`) | What | Source | Version | Licence / terms |
|---|---|---|---|---|
| `quran-uthmani.txt` | Quran Arabic text, Uthmani script, with pause marks, sajdah and rub-el-hizb signs; format `sura|aya|text` | https://tanzil.net/download/ | Tanzil Quran Text v1.1 (Feb 2021) | Verbatim copies only, no changes; credit Tanzil with a link; keep the copyright notice (included at the end of the file) |
| `en.sahih.txt` | English translation, Saheeh International | https://tanzil.net/trans/en.sahih | Last update Apr 24, 2011 | Tanzil translations: non-commercial use only |
| `bn.bengali.txt` | Bengali translation, Muhiuddin Khan | https://tanzil.net/trans/bn.bengali | Last update Apr 30, 2011 | Tanzil translations: non-commercial use only |
| `quran-data.xml` | Metadata: suras, juz, hizb quarters, manzils, rukus, Medina Mushaf pages (604), sajdas | https://tanzil.net/docs/quran_metadata | v1.0 | `license="cc-by"`, (C) 2008-2009 Tanzil.info |

### Mushaf lines

`assets/mushaf/madina-lines.txt` says how many words stand on each line of each of the 604 pages of the printed Madinah Mushaf (1405 AH edition). It holds **no Quran text**: the app cuts the unchanged Tanzil text at these places.

- Source: see `CONTENT_LICENSES.md`. Checked when it was made: the number of words of every ayah and the page of every ayah agree with the Tanzil text and page table, and the lines agree with a second data set (npm `open-quran-view`, MIT) for all but two of the ayahs it has (8:6 and 36:52, one word each, where that data set counts words differently).
- `MushafLinesTest` proves on every build that the pages together show every word once, in order and unchanged.

### City list

`assets/dua/hadith.tsv` holds hadiths with supplications, unchanged from HadeethEnc.com; see [hadith/README.md](hadith/README.md). `assets/dua/parts.tsv` marks the words to say in them, for reading a dua directly. `assets/adhan/aaqib-azeez.mp3` is the adhan of the app, unchanged; its source stands in [CONTENT_LICENSES.md](../CONTENT_LICENSES.md).

`assets/dua/passages.tsv` holds places in the Quran and how far each entry has been checked, no texts; see [docs/ISLAMIC_CONTENT_VERIFICATION.md](../docs/ISLAMIC_CONTENT_VERIFICATION.md). `assets/names/suras.bn.tsv` holds the Bengali sura names; see [names/README.md](names/README.md).

`assets/cities/cities.tsv` holds place names and coordinates for prayer times, so that choosing a city needs no internet. It is **not** religious content.

- Source: [GeoNames](https://www.geonames.org) (CC BY 4.0), through the npm package `all-the-cities` (MIT). Changed: smaller places left out, columns reduced, Bengali names and newer spellings added for Bangladesh.
- 19 district towns of Bangladesh were missing from the source and were added by hand with **approximate** coordinates. A small error moves prayer times by seconds.
- Format: `names|other spellings|Bengali name<TAB>country<TAB>latitude<TAB>longitude<TAB>time zone`, largest first.

### Land outline

`assets/map/land.bin` is the outline of the land for the Qibla map: numbers only, no borders and no names. Source: Natural Earth 1:110m land (public domain), converted by `map/build_coast.py`.

### Updates

`assets/updates/v1.json` comes with the app **and** is the file that installed apps read about once a day from the `main` branch. It is for corrections and counts before Google's holiday calendar, which the app reads by itself. A change on `main` reaches every user, so:

- Enter a month only after a named authority announced it and two independent reports agree on the day. No forecasts and no calculated dates. `month` is `year-month` of the Hijri calendar, `first` its first day.
- `source` is shown to the user. `url` is where it was read, `checked` the day. Raise `updated` with every change; the app ignores an older file.
- `times` holds published differences from the calculation, in minutes for each prayer, with the first and last day they were compared for: `{"country", "method", "from", "to", "minutes": {"MAGHRIB": 2}, "source", "url", "checked"}`. Not from a single day.
- The app leaves out a month more than 2 days from the calculated one, and more than 10 minutes for a prayer.
- Never change the meaning of a field. A new format gets a new file (`v2.json`).

### Updating

Quran content downloaded 2026-12-17. To update a file: download it again from the source, update `SHA256SUMS`, the table above and `CONTENT_LICENSES.md`, and say why in the commit message.

The `assets/` folder is packaged into the app as-is (see `app/build.gradle.kts`).
