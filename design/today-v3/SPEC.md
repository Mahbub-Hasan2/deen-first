# Today, third version

Asked for by the founder on 26 December 2026, after using the app on his phone (360 x 800 dp). Pictures: `night-2-goals.png` and `afternoon-5-goals.png`, with their HTML beside them. Where this page and `design/SPEC.md` differ, this page is newer. All rules in `CLAUDE.md` stay.

Order from top to bottom: greeting, door, place, goals, Ramadan, Deen Focus, shortcuts. During Ramadan its two times stay directly below the door, as now.

## 1. The ground of the page

- Light theme: the page is `#F3F6F0` instead of white, and what belongs together stands on a white panel: corner 24, 16 dp from the edge, 12 dp between panels, no shadow, no border. Lines inside a panel `#E9EFE6`.
- On a white panel a quiet button or the ground of an icon is `#EAF1E7`.
- The bar with the four tabs stays white. The gap around the way of the day and around its marks takes the colour of the page; the inside of an open mark stays white. The track of the way is `#D9E3D4`.
- Dark theme: the page keeps its colour, and the panels use `surfaceContainerLow`.
- Do the same on the other pages, in a commit of its own: grounds that were `#EFF4EC` directly on the page become white, because they would no longer be seen. Rows on the page may stay rows. The readers of the Quran, the gate and the sheets keep their colours.
- `ColorContrastTest` must also measure the texts on the new page colour.

## 2. The door

- When the next prayer is on the next day, the small line says "Next prayer, tomorrow" / "পরের নামাজ, আগামীকাল". TalkBack says it too. Reason: tomorrow's Fajr in the door and today's Fajr beside it differ by a minute and look like a mistake.
- About 20 dp less empty space between the greeting and the door and around the line with the place. The door keeps its size. Touch targets stay at least 48 dp.

## 3. Goals of today: one touch for each

Rings plus one bar meant two steps: choose a ring, then press the button. Now each goal is a row with its own button.

- Heading: "Today's goals", beside it quietly "0 of 2", at the end "+ Add" (opens the same page as adding an Amal now).
- Row, at least 72 dp: ring of 48 dp with the icon and the progress, name (17 sp, 600), one line with the count ("0/1 pages, Al-Baqara 30"), one button of 48 dp height.
- The first open goal has the filled button, the others the quiet one. Goals of the lock come first, exactly as `firstChoice` decides now, and carry the lock mark while the lock asks for them. Otherwise the user's own order stays.
- Buttons: Quran "Read". Khatm "Read", if it opens the next place of the plan; otherwise it stays "Open". A counter with a target up to 10: "+1". A larger counter: "Count", which opens the counter page, because nobody presses +1 a thousand times here. Yes/no Amal: "Done".
- A touch on the row beside the button opens the sheet with everything else (`GoalMore`). Nothing that can be done today may get lost: +1 and "read elsewhere" for every goal, undo, pause, change the goal, edit. A long press may stay as a second way.
- A goal that has just been reached shows a filled tick and stays where it is until the page is left, so that no other button moves under the finger. After that, reached goals fold into one row at the end, "2 done, show", which opens in place. Paused and resting goals are in the fold too, and are not counted as done.
- More than 5 open goals: show 5, then a row "Show all".
- All done: all goals folded, and the existing calm sentence. No confetti, no streaks, no blame.
- Letters larger than 1.3: the button stands below the text.
- `TodayGoal`, its actions and the counting stay as they are. This changes only how they are shown.

## 4. Ramadan

- `RamadanToday` is shown from 60 days before the expected first day (now 10), every year, by the user's own calendar with his corrections. On 26 December 2026 it is therefore already there: 44 days.
- It is still shown on the 1st and 2nd of Shawwal and is gone on the 3rd. So `TOLD` becomes 2, and the tests for it change with this decision: 60 days before, 61 days before, last day, 1st, 2nd and 3rd of Shawwal, and a second year.
- Before Ramadan: a deep panel, corner 24, from `#0A2D3B` to `#0A4635`, a drawn crescent, "44 days until Ramadan" with the number in `Palette.Glow`, below it "Expected February 8, by the moon" / "সম্ভাব্য ৮ ফেব্রুয়ারি, চাঁদ সাপেক্ষে". It must always be clear that the day is expected and not certain. A touch opens the Ramadan page. One day before, the existing words stay.
- After Ramadan the same panel with the existing words. During Ramadan nothing changes.

## 5. Deen Focus and shortcuts

- Invitation: "Goals first, then other apps" / "আগে লক্ষ্য, তারপর অন্য অ্যাপ", below it "Set up Deen Focus" / "দ্বীন ফোকাস চালু করুন". Closing it stays possible. The other states keep their words.
- "Duas and adhkar" gets its own icon, two open hands, as drawn in the HTML. The book belongs to the Quran only.
- The four shortcuts stand on one white panel.

## Checked when drawing

At 360 dp in Bengali both pictures fit, and with two goals both buttons are visible without scrolling. Not drawn: English, Arabic, dark, large letters. Compose may need small changes there.
