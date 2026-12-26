# Bengali sura names

`../assets/names/suras.bn.tsv` holds the names shown in the Bengali interface. The Arabic interface shows Tanzil's Arabic names, the English one Tanzil's transliteration.

| | |
|---|---|
| Source | Wikidata, the Bengali labels of the 114 items that are an instance of *surah* ([Q234262](https://www.wikidata.org/wiki/Q234262)), read on 25 December 2026. Item and revision of each: `suras.bn.origin.tsv` |
| Licence | [CC0 1.0](https://www.wikidata.org/wiki/Wikidata:Licensing): may be copied, changed and redistributed |
| Checked by script | 114 items, each number once; the Arabic name of each item is the Arabic name in `quran-data.xml` |
| Changed | The leading word "সূরা" was taken off. Ten spellings follow the article titles of the Bengali Wikipedia, because Wikidata had lost the sign that keeps two letters apart (নম্‌ল became নম্ল) or has an uncommon form: `suras.bn.corrections.tsv` |
| Compared | All 114 names with the list [কুরআনের সূরার তালিকা](https://bn.wikipedia.org/wiki/কুরআনের_সূরার_তালিকা), 26 December 2026. What still differs is only the article (আল, আন, আর …) and small variants that both use |
| **Not** checked | Wikidata is written by volunteers. This is a sourced list, not an official one, and no scholar or language editor has reviewed it |

For a reviewer:

- Six names are another known name of the same sura than the Arabic one shown: 17 (বনী-ইসরাঈল / الإسراء), 40 (মু'মিন / غافر), 41 (হা-মীম সেজদাহ্ / فصلت), 76 (দাহর / الانسان), 94 (ইনশিরাহ / الشرح), 111 (লাহাব / المسد).
- The spelling is not uniform: ক্ব beside ক for ق (ক্বাফ, ক্বদর, but কলম, কিয়ামাহ); a closing হ্ in some names; the article only in some (আল-ইমরান is part of the name, আর-রাহমান is not consistent with the rest).

## Replacing the list

1. Take a list from a source that allows redistribution in a free, GPL-licensed app (public domain, CC0, CC BY, or written permission). A list by the Islamic Foundation Bangladesh, with written permission, would be the best one.
2. Fill in `suras.bn.template.tsv`: `# source:`, `# licence:`, `# checked by:` and the last column of all 114 rows. Save it as `../assets/names/suras.bn.tsv`.
3. Put its SHA-256 into `../SHA256SUMS` and `ContentChecksums.expected`, and the source into `CONTENT_LICENSES.md`.
4. Run the unit tests. `SuraNamesTest` refuses missing, double or misplaced names, and a list without source, licence and checker.

Numbers, Arabic names, reading places and bookmarks do not depend on this list.
