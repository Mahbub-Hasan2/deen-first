# Quran, third version (final)

Chosen by the founder on 27 December 2026, so that this page belongs to the new Today (`design/today-v3`). It replaces the look of the four tabs in section 6 of `design/SPEC.md`. What that section says about the Mushaf and about never shortening an ayah stays, and so do all rules in `CLAUDE.md`.

Pictures are 360 x 800 dp; the HTML beside each is the exact source. 01, 02 "Mine" and scrolled; 03 suras; 04 first day; 05 to 07 dark. `search.svg` is the new search icon. The sura in the pictures is only an example.

## 1. Green top

- Fills the width from the top of the screen, behind the status bar (light icons there in both themes). Gradient `#05291F`, `#0A4635` at 46 %, `#0D5C45`. No star pattern and no rounded box any more. It is the same green at every hour: the sky belongs to Today.
- Head: "Quran" 24 sp, 600; at the end search and settings, 48 dp each, line icons in white. Use `search.svg` wherever the app searches.
- Tabs: 48 dp, ground white at 12 %, chosen tab white with `#0A4A38`, others `#E4EFE9`. Words are never cut; with large letters the tabs scroll sideways or take two lines, as now.
- While scrolling the head goes away and the tabs stay below the status bar on the solid green. The content ends cleanly at the lower edge of that green, so nothing is seen between tabs and clock. The green may not be built again while scrolling.

## 2. "Mine"

- The arch of Today in `#FFE7B3`, with two fainter lines around it. In it: the Arabic name (38 sp, `#FFE7B3`), "An-Nisa, ayah 100" (19 sp, 600), "Page 94, Juz 5" (14 sp). In the Arabic interface the name is shown once.
- Below it the open Mushaf exactly as it is built now (`OpenBook`), at .95 of its present size, with golden light behind. Text, lines, highlight, order of the pages and the description for TalkBack do not change. The words above stand at least 6 dp from the book.
- Button "Read from here", 50 dp, white with `primary` of the light theme, as wide as the book. The ribbon does not touch it.
- White sheet, corners 26 dp, 26 dp over the green. First on it one card (`surfaceContainerLow`, corner 24): today's amount with its ring, a thin line, Khatm with its 30 bars. Both halves open what they open now. At 360 x 800 dp the whole card is seen without scrolling. With letters larger than 1.3 the halves stand one below the other.
- "1 page" and "2 pages": the word follows the number, as on Today.
- Recently opened: one line that scrolls sideways, each sura only once with its latest place: "Al-Kahf, ayah 98". The name is dark, the ayah quiet. Nothing is removed from the history itself; "See all" shows it as now.
- Common suras: three columns. If the last line has room, the next place is a dashed field "+ Add" / "+ যোগ", which opens the same page as "Edit". The default list does not change.
- What else stands on this page today (daily recitation and so on) follows below in the same form. Nothing may get lost.
- First day: Al-Fatiha, page 1, button with the existing words for the start, no "recently opened".

## 3. Suras, Juz, Favourites

- Same green top (176 dp) with the white sheet over it. The list scrolls under the tabs.
- Suras: rows of 68 dp, number in a field of 40 dp with corner 14, name, "Makki, 7 ayahs", Arabic name at the end. The sura being read has its number on `primary` and says "You are here, ayah 100"; the frame around it goes. A touch asks as now (`WhereSheet`).
- The separate search field at the top of the suras goes, because search is in the head of all four tabs.
- Juz: the 30 doors and their panel as now, on the sheet. Favourites: rows like the suras. Empty states keep their words.

## 4. Other pages

Reader, search page, history, `GoToSheet`, `WhereSheet` and settings keep their design. Landscape and tablets: green over the full width, content at most `Space.maxWidth`.

## Checked when drawing

Smallest contrast on the green 4.6 to 1. Not drawn: English, Arabic, large letters, Juz, Favourites, landscape.
