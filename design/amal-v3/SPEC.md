# Amal, third version (final)

Chosen by the founder on 27 December 2026: more modern, and above all easier to use. It belongs to `design/today-v3` and `design/quran-v3` and uses their green, arch and sheet. It replaces the look of the tab Amal in `design/SPEC.md`. All rules in `CLAUDE.md` stay.

Pictures are 360 x 800 dp; the HTML beside each is the exact source. 01 one Amal; 02, 03 four, scrolled; 04 all done; 05 none yet; 06 to 08 dark. New icons: `undo.svg`, `full_screen.svg`, `edit.svg`.

## 1. The arch of beads

- Green top from edge to edge as on the Quran page, 452 dp high, 392 dp when nothing is counted (04, 05). Light status bar icons in both themes.
- 33 beads stand along the arch at equal distances, starting at the lower left; the one at the top is larger. They show the share of the goal: `lit = floor(33 * count / target)`, at least 1 as soon as something is counted, all 33 only when the goal is reached. With a goal of 33 each touch lights one bead. The number of beads is only a picture and claims nothing. In Arabic they also run from the start side.
- Inside: name (18 sp, 600), count (88 sp, 72 sp from four digits, smaller if it does not fit, never cut), "of 1000" / "১০০-এর মধ্যে".
- **A touch anywhere in the arch counts one**, and so does the white button of 92 dp. To the left "Undo" / "একটা কম": takes one away, off at 0. To the right "Full screen" / "বড় করুন": opens the counter page that exists now.
- Fast touches: each one counts, also while a bead is still lighting up. The count is shown at once and is not lost when the page is left. Vibration as now (`rememberCountHaptics`), also for the arch.
- A finger that scrolls does not count.
- A new bead lights up in 180 ms; reaching the goal lets the light run once along the beads in 700 ms. Nothing loops. Respect the phone's animator scale. A touch may draw only the number and the changed bead again, not the whole green.
- TalkBack: arch and button are one element, "Istighfar, 42 of 100, count one more", with the new count said politely. The beads are not read.
- What stands in the arch: the last chosen counter, otherwise the first open one, exactly by the rule that is in `AmalScreen` now. It never changes by itself while the page is open, so that a touch never counts for another Amal. When its goal is reached it stays and can be counted further, as now.
- 04 "All done for today" is shown when the page is opened and nothing is open. A touch on a counter in the list brings it back into the arch. If only yes/no Amal are open, the arch shows how many are left and points to the list, without the button.
- 05 no Amal yet: unlit beads and one friendly sentence.

## 2. The sheet

- "Your Amal" / "আজকের আমল" and quietly "1 of 4", in one card like the goals on Today. Paused ones are not counted, as now.
- Rows of 70 dp: ring of 46 dp, name, state, pencil of 48 dp.
  - Counter: a touch puts it into the arch and scrolls to the top. Its row is lifted (white, dark `#23402F`). The counter page is now reached with "Full screen".
  - Yes/no: a touch marks it or takes the mark away, as now. While open its line says "Touch when done" / "পড়া হলে চাপুন".
  - Paused: pause icon, quiet, as now.
- Lock mark, label (Fard, Sunnah and so on), reminder time and `PendingCard` stay visible as now.
- Icons by kind: beads for counters; sun and moon for the two suggestions morning and evening adhkar; the check for other yes/no Amal.
- The form behind the pencil does not change, nor do its rules (`rememberRuleChange`).
- Quick add: one line that scrolls sideways, first "My own" (filled), then the suggestions that are not in the list. With letters larger than 1.3 they wrap.
- No Amal yet (05): the suggestions as rows, below them "Add my own Amal". They say that the user chooses the number; no number is recommended.
- Duas and adhkar: a tile at the end.

## 3. Scrolling

- When the white button has gone under the head, the head shows name, count and a small "Count" button of 48 dp touch height, so that one can go on counting. It is there only while a counter is in the arch.

## 4. Other cases

- The counter page keeps its functions and gets the green, the arch of beads and the white button, larger. The same for the counter of make-up prayers. The whole page can be touched to count, as now.
- Landscape: arch at the start, sheet at the end, if that is simpler than one below the other. Tablets: content at most `Space.maxWidth`.

## Checked when drawing

Smallest contrast on the green 5.3 to 1. Not drawn: Arabic, large letters, landscape, the counter page, only yes/no Amal.
