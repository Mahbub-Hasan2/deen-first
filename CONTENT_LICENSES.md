# Content licences

The GPL licence covers the **code only**. The content below is bundled with the app under its own terms and is kept in the `content/` folder. It is **not** relicensed under the GPL.

| Content | Source | Terms (summary) |
|---|---|---|
| Quran Arabic text (Uthmani, v1.1) | [Tanzil Project](https://tanzil.net) | Verbatim copies may be redistributed; **changing the text is not allowed**; Tanzil must be credited with a link to tanzil.net; the copyright notice must be kept in all copies. |
| Quran metadata (pages, juz, hizb, sajda) | [Tanzil Project](https://tanzil.net/docs/quran_metadata) | Creative Commons Attribution (`license="cc-by"` in the file), (C) 2008-2009 Tanzil.info |
| English translation: Saheeh International (`en.sahih`) | [Tanzil translations](https://tanzil.net/trans/) | **Non-commercial use only**. Any other use requires permission from the translator or publisher. |
| Bengali translation: Muhiuddin Khan (`bn.bengali`) | [Tanzil translations](https://tanzil.net/trans/) | **Non-commercial use only**. Any other use requires permission from the translator or publisher. |
| Bengali names of the suras (`content/assets/names/suras.bn.tsv`) | [Wikidata](https://www.wikidata.org), Bengali labels; 10 spellings after the article titles of the Bengali Wikipedia; see `content/names/README.md` | CC0 1.0; a spelling is a fact, no text was copied |
| 37 hadiths with grade, collection and translation in Bengali and English (`content/assets/dua/hadith.tsv`; `parts.tsv` marks the words to say, the whole text is always one touch away) | [HadeethEnc.com](https://hadeethenc.com), Encyclopedia of Translated Prophetic Hadiths: Arabic v1.9.0, English v1.25.0, Bengali v1.59.0 | May be downloaded and republished: **no modification, addition or deletion**; publisher and source named; version number stated; the publisher told of any note; updated to the latest version; no inappropriate advertisements. See `content/hadith/README.md` |
| Arabic font: Old Madina, reduced to one weight and the signs of the Quran text, with the two rhombus signs of 11:41 and 12:11 added (`content/fonts/build_quran_font.py`) | DigitalKhatt (https://github.com/DigitalKhatt) | SIL Open Font License 1.1 |
| Interface font: Anek Bangla, reduced to the normal width and weights 400–700 | Copyright 2021 The Anek Project Authors (https://github.com/EkType/Anek) | SIL Open Font License 1.1 |
| Outline of the land on the Qibla map (1:110m) | [Natural Earth](https://www.naturalearthdata.com), stored as numbers by `content/map/build_coast.py` | Public domain |
| Adhan (`content/assets/adhan/aaqib-azeez.mp3`), unchanged | ["The Adhan - Muslim Call to Prayer"](https://commons.wikimedia.org/wiki/File:The_Adhan_-_Muslim_Call_to_Prayer_-_Aaqib_Azeez.mp3), called by Aaqib Azeez; uploaded to Wikimedia Commons as own work by the user Atcovi | CC0 1.0 |
| Icons: Material Symbols Rounded | Google | Apache-2.0 |
| Icons of the navigation, of Today and of what they stand for elsewhere (`design/today-v3/icons`) | Drawn for Deen First | GPL-3.0-or-later |
| Prayer-time calculation: Adhan (`adhan2` 0.0.7) | [Batoul Apps](https://github.com/batoulapps/adhan-kotlin) | MIT licence |
| Line breaks of the printed Madinah Mushaf (number of words per line; no text) | The King Fahd Complex Mushaf, 1405 AH edition; counted from the page data of [quran-madina-html](https://github.com/tarekeldeeb/quran-madina-html) (Waqf GPL 2.0, layout by [DigitalKhatt](https://github.com/DigitalKhatt/digitalkhatt.org)) | Facts about the printed page, stored as numbers |
| Time zone of each city | npm package `@photostructure/tz-lookup`, checked against the country table of the IANA time zone database | CC0 1.0 / public domain |
| City names and coordinates | [GeoNames](https://www.geonames.org), taken from the npm package `all-the-cities` (MIT) and adapted | CC BY 4.0 |

## Important for forks
Deen First uses the translations under Tanzil's **non-commercial** terms because the app is free, with no ads and no payments. If you build a commercial product from this code, you must get your own permission from the translators or publishers, or use different content.

## Integrity
The Quran text and translations are stored byte-for-byte as published. The build checks them with SHA-256 checksums, so no letter can change by accident.

Exact files, versions and SHA-256 checksums: see [content/README.md](content/README.md) and [content/SHA256SUMS](content/SHA256SUMS).
