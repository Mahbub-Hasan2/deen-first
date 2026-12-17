# content/

Bundled Quran content. **Never edit these files by hand.** Each file is stored exactly as downloaded from its source and is checked by SHA-256 (`SHA256SUMS`) in the unit tests on every build.

| File (under `assets/tanzil/`) | What | Source | Version | Licence / terms |
|---|---|---|---|---|
| `quran-uthmani.txt` | Quran Arabic text, Uthmani script, with pause marks, sajdah and rub-el-hizb signs; format `sura|aya|text` | https://tanzil.net/download/ | Tanzil Quran Text v1.1 (Feb 2021) | Verbatim copies only, no changes; credit Tanzil with a link; keep the copyright notice (included at the end of the file) |
| `en.sahih.txt` | English translation, Saheeh International | https://tanzil.net/trans/en.sahih | Last update Apr 24, 2011 | Tanzil translations: non-commercial use only |
| `bn.bengali.txt` | Bengali translation, Muhiuddin Khan | https://tanzil.net/trans/bn.bengali | Last update Apr 30, 2011 | Tanzil translations: non-commercial use only |
| `quran-data.xml` | Metadata: suras, juz, hizb quarters, manzils, rukus, Medina Mushaf pages (604), sajdas | https://tanzil.net/docs/quran_metadata | v1.0 | `license="cc-by"`, (C) 2008-2009 Tanzil.info |

Downloaded 2026-12-17. To update a file: download it again from the source, update `SHA256SUMS`, the table above and `CONTENT_LICENSES.md`, and say why in the commit message.

The `assets/` folder is packaged into the app as-is (see `app/build.gradle.kts`).
