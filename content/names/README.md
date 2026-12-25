# Bengali sura names

The app shows the names of the suras from Tanzil's metadata: Arabic in the Arabic interface, the transliteration in the others.
It has no Bengali list, because none with a clear source and licence has been found, and the names are not generated or guessed.

To add one:

1. Take a list from a source that allows redistribution in a free, GPL-licensed app (public domain, CC0, CC BY, or written permission).
2. Copy `suras.bn.template.tsv` to `../assets/names/suras.bn.tsv`. Fill in `# source:`, `# licence:` and `# checked by:`, and the last column of all 114 rows. Do not change the first three columns; they come from `quran-data.xml`.
3. Add its SHA-256 to `../SHA256SUMS` and to `ContentChecksums.expected`.
4. Add the source to `CONTENT_LICENSES.md`.
5. Run the unit tests. `SuraNamesTest` refuses a list with missing, double or misplaced names, or without source, licence and checker.

Nothing else is needed: the app uses the file as soon as it is there. Numbers, Arabic names, reading places and bookmarks do not depend on it.
