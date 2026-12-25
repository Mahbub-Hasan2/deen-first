# Verification of Islamic content

What religious content the app holds, how far each part has been checked, and how the next step is taken. **No content in this app has been reviewed by a scholar yet**, and the app says so where it matters.

## The five states

| State | Meaning | Shown in the app |
|---|---|---|
| Pending Source Verification | It is not clear where the text comes from | No |
| Source Verified | The named source was opened and holds it | No |
| License Verified | The source also allows it to be redistributed | No state of its own for long: the next one follows at once |
| Pending Scholar Review | Source and licence are clear; a scholar still has to look | Yes, with the note "Not yet reviewed by a scholar" |
| Scholar Verified | A named, qualified scholar has approved it in writing | Yes, with name and date |

The rules are in `DuaPassage.status` and are tested in `VerifiedContentTest`:

- Without source **and** licence nothing is shown, whatever else is written beside it.
- A review does not replace a missing source.
- A review needs a name and a date, and a written record in `content/review/records/` that names the entry. Otherwise the build fails.

## What there is

| Content | Source | State |
|---|---|---|
| Arabic text of the Quran | Tanzil, Uthmani, byte for byte, checked by SHA-256 on every build | Source and licence verified |
| Bengali translation (Muhiuddin Khan), English translation (Saheeh International) | Tanzil, byte for byte | Source and licence verified (non-commercial use) |
| 39 passages on the page "Duas from the Quran": 3 for morning and evening, 5 for the night, 31 supplications | Only their places are stored (`content/assets/dua/passages.tsv`); the text shown is the Quran text above | **Pending Scholar Review**: the choice of passages, and the times |
| Hadith references for those times (7 numbers) | Found in a digital copy of the collections; not compared with a printed edition | **Pending Scholar Review** |
| Morning and evening adhkar from the hadith | Not in the app. 12 further references are listed for a reviewer in `content/review/morning-evening-hadith.tsv` | **Pending Scholar Review**, and no licensed Bengali translation or pronunciation |
| Bengali names of the 114 suras | Wikidata, CC0. Numbers and Arabic names compared with Tanzil by script | Source and licence verified; spelling not reviewed |
| Prayer times, Qibla, Hijri dates | Calculated; the app calls them calculated | Not a religious text |

Nothing here was written, translated or graded by an AI. Bengali pronunciation of Arabic does not exist in the app: it would have to be written by someone qualified, because it can change meanings.

## The list for the reviewer

`content/review/morning-evening-hadith.tsv` names the collection, the number, a few identifying words as they stand in the source, and the grades recorded there with the name of who gave them. Things a reviewer should look at first:

- The graders differ on three entries: Abu Dawud 5072 and at-Tirmidhi 3389 ("we are pleased with Allah as Lord"), and Abu Dawud 5090 ("grant me health in my body").
- In Sahih Muslim two numbering systems are in use; both are given.
- For Abu Dawud 5082 one English translation on the web says "thirty three times". The Arabic of the source says three times (ثلاث مرات). The app states no number.

The references come from the [hadith-api](https://github.com/fawazahmed0/hadith-api) data set. It gathers texts of other sites, whose terms are not all clear. So the texts themselves were **not** copied into this repository, only facts: numbers, grades and a few words to find the place.

## How a review is recorded

1. A qualified scholar receives the list of entries and checks wording, reference, grade, time and number of repetitions, translation and pronunciation.
2. The scholar signs a short statement: name, qualification, date, the `id` of every entry approved, and every change asked for.
3. With the scholar's consent the statement is stored as a text file in `content/review/records/`.
4. The last column of the entry becomes `name; yyyy-mm-dd`, and the checksum of the file is renewed.
5. The page then shows the name and date instead of the note.

## Known damage in the Bengali translation

In 17 ayahs of the Bengali file one letter was lost at the source and reads like `?2470;`:
3:97, 5:64, 6:151, 9:28, 9:86, 16:5, 17:111, 18:95, 22:41, 24:60, 26:211, 27:19, 27:64, 40:3, 46:15, 59:23, 65:6.

The app does not repair it, because translations are never changed here. It has to be reported to Tanzil, or replaced by a corrected file of the publisher. The supplications in 27:19 and 46:15 were left out of the page for this reason.
