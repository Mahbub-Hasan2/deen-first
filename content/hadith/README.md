# Hadiths with supplications and adhkar

`../assets/dua/hadith.tsv` holds the hadiths of the page "Duas and adhkar".

| | |
|---|---|
| Source | [HadeethEnc.com](https://hadeethenc.com), Encyclopedia of Translated Prophetic Hadiths, the CSV files of 26 December 2026: Arabic v1.9.0, English v1.25.0, Bengali v1.59.0 |
| Terms (quoted from its home page) | "Contents of the translations can be downloaded and republished under the following terms: No modification, addition, or deletion of the content. Clearly refer to the publisher and source (HadeethEnc.com). Mention the version number when republishing the translation. Notify the source (HadeethEnc.com) of any note on the translation. Update translations according to the latest version issued by the source. Do not include inappropriate advertisements when displaying the content." |
| How they are kept here | Text, translation, grade and collection are taken over by script, unchanged. A dua opens with the words that are said and their translation, both exact words of the publisher (`parts.tsv`); the whole hadith with grade, source and version stands under "Details" on the same page |
| What is ours | Which hadiths were chosen, the headings, the notes on faults at the source, and the places of the words to recite, in `choice.tsv` and `parts.tsv`. Where a hadith only names a remembrance, its words come from another hadith of the same source, and the details say from which |
| Review | No scholar has reviewed the choice yet. See [docs/ISLAMIC_CONTENT_VERIFICATION.md](../../docs/ISLAMIC_CONTENT_VERIFICATION.md) |

## Bringing them up to date

1. Download the three files: `https://hadeethenc.com/en/browse/download/ar/csv`, `…/en/csv`, `…/bn/csv`.
2. `python3 -I build_hadith.py ar.csv en.csv bn.csv`. It writes `hadith.tsv` and `parts.tsv`, and stops when a hadith or a word to recite is not found. Reviews already written into the third column have to be entered again, and only for hadiths whose text did not change.
3. Renew both checksums in `../SHA256SUMS` and `ContentChecksums.expected`, the version in `HadithDuasTest` and in `CONTENT_LICENSES.md`, and run the unit tests.
