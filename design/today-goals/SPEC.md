# Goals on Today: one touch opens

Asked for by the founder on 27 December 2026, after using the built page: until now a goal had to be chosen first and then opened with the button below. This replaces section 3 of `design/today-v3/SPEC.md` where it differs. Pictures are 360 x 800 dp, 01 as opened, the others scrolled to the end, the HTML beside each is the exact source.

## 1. Fields

- The bar below the goals with its button is gone, and so is choosing. **Each goal is a field of its own that opens with one touch:**

| Goal | A touch |
| --- | --- |
| Quran, Khatm | opens the reader where the button "Read" opened it |
| Counter, also a short one up to 10, and make-up prayers | opens its counter page |
| Yes/no Amal | marks it, or takes the mark away, as on the tab Amal |
| Paused | opens its options |

- **The next goal is large (01).** The first open goal (`firstChoice`) stands as a green field of 156 x 184 dp at the start: an arch of 21 beads that shows its progress (the drawing code of `BeadArch`, smaller), in it the count of a counter, otherwise the icon, below name and what is left. Ground `linear-gradient(170deg, #0A3B2C, #0C5A43)`, the same in both themes. The beads fill once when Today is first seen.
- Beside it two smaller fields of 88 dp: ring of 42 dp, name, count. The others follow below, three beside each other, ring above the words (03). Ground `#F1F5EF`, dark `#16291F`, corner 22 (large 24), gap 8, no common ground any more. A field shrinks a little while it is touched. Nothing scrolls sideways, all goals are seen.
- A reached goal says "Done" / "হয়েছে" in `primary` instead of "1000/1000"; the numbers are in its options.
- Order: open goals first, in the order of now, then resting and paused, then done. **It never changes under the finger:** only when Today is opened or come back to, or a new day begins; the fields then move in 250 ms, or at once without animations. A yes/no goal marked in the large field stays there with a tick until then.
- 1 open goal and nothing else: the green field over the whole width, 112 dp high, arch at the start, words beside it. 2 goals: the large one and one field beside it of the same height, ring above the words.
- All done (04): no large field; all are equal, three beside each other (2 or 4: two). The existing calm sentence stays where it is.
- The large field is only the next one, not a more important one: no word like "hurry", no warning, no comparison.
- The lock mark stays on the ring, resting and paused stay quiet, all as now. The time or the part of the prayer that is due stands in place of the count, as now.
- A long name has two lines before it ends with dots; fields in one line are equally high.

## 2. Options (02)

- The three dots, or a long press on the field, open the sheet that exists now (`GoalMore`). Place to touch 44 x 48 dp in the large and the lower fields, 40 dp wide and the whole height in the ones beside it; it must never open the goal.
- "Open the counter" leaves the sheet, because the field does it. The rest stays: one more, edit, plan of the Khatm, how much and at what time for the Quran, notes on the plan. For Yes/no also "Undo". Nothing that can be done today may get lost.
- The ayah and page where the reader goes on, which stood in the bar, stand under the title in the sheet of the Quran.

## 3. Check

- Tests: a touch on each kind of goal; dots and long press open the sheet and nothing else; paused; done goals open as well; 1, 2, 3, 4, 5, 6 and 9 goals; coming back from the counter shows the new count.
- TalkBack: a field is one button with name, count and what it does ("opens the counter", "marks as done"); the dots are a second one, "Durood: more".
- Letters larger than 1.3: the large field over the whole width, the others at most two beside each other, from 1.8 one.
- The order does not change while a finger is down or right after a touch; next goal after coming back from the counter.
- English, Arabic (mirrored), landscape, dark theme.

Five pictures. Not drawn: 1, 2 and 4 goals, lock mark, paused, Arabic, large letters.
