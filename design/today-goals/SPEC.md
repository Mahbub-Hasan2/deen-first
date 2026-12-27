# Goals on Today: one touch opens

Asked for by the founder on 27 December 2026, after using the built page: until now a goal had to be chosen first and then opened with the button below. This replaces section 3 of `design/today-v3/SPEC.md` where it differs. Pictures are 360 x 800 dp, scrolled to the end, the HTML beside each is the exact source.

## 1. Fields

- The bar below the goals with its button is gone, and so is choosing. **Each goal is a field of its own that opens with one touch:**

| Goal | A touch |
| --- | --- |
| Quran, Khatm | opens the reader where the button "Read" opened it |
| Counter, also a short one up to 10, and make-up prayers | opens its counter page |
| Yes/no Amal | marks it, or takes the mark away, as on the tab Amal |
| Paused | opens its options |

- Ring of 46 dp above at the start, name and count below, three dots above at the end. Corner 22, gap 8, no common ground behind them any more. The field shrinks a little while it is touched.
- 1 goal: one field over the whole width with the text that stands there now ("Al-Baqara, ayah 30"). 2 or 4: two beside each other. 3, 5 and more: three beside each other, going on in the next line. Nothing scrolls sideways any more, all goals are seen.
- The first open goal (`firstChoice`) has a slightly stronger ground, `#DDEEE4`, dark `#23402F`: this is the next one. Others `#F1F5EF`, dark `#16291F`. No word and no colour of warning. When all is done none has it.
- The lock mark stays on the ring, resting and paused stay quiet, all as now. The time or the part of the prayer that is due stands in place of the count, as now.
- A long name has two lines before it ends with dots; fields in one line are equally high.

## 2. Options (02)

- The three dots, or a long press on the field, open the sheet that exists now (`GoalMore`). Place to touch 44 x 48 dp; it must never open the goal.
- "Open the counter" leaves the sheet, because the field does it. The rest stays: one more, edit, plan of the Khatm, how much and at what time for the Quran, notes on the plan. For Yes/no also "Undo". Nothing that can be done today may get lost.
- The ayah and page where the reader goes on, which stood in the bar, stand under the title in the sheet of the Quran.

## 3. Check

- Tests: a touch on each kind of goal; dots and long press open the sheet and nothing else; paused; done goals open as well; 1, 2, 3, 4, 5, 6 and 9 goals; coming back from the counter shows the new count.
- TalkBack: a field is one button with name, count and what it does ("opens the counter", "marks as done"); the dots are a second one, "Durood: more".
- Letters larger than 1.3: at most two beside each other, from 1.8 one. English, Arabic (mirrored), landscape, dark theme.

Not drawn: 1, 2 and 4 goals, lock mark, paused, Arabic, large letters.
