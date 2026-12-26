# Today, third version: the same page, tidier

Asked for by the founder on 26 December 2026. He looked at the page as it is on his phone (360 x 800 dp) and likes it. **It is not redesigned**: white page, door, rings, one bar with one button. It only becomes calmer and better ordered, and Ramadan comes in. An earlier draft in this folder with white panels on a tinted page and a list of goals was turned down; do not use it.

Pictures: `night-2-goals.png`, `night-5-goals.png`, with their HTML. Where this page and `design/SPEC.md` differ, this page is newer. All rules in `CLAUDE.md` stay. No colour of the theme changes.

## 1. Order and space

- From top to bottom: greeting, door, place, goals, Ramadan, Deen Focus, shortcuts. During Ramadan its two times stay directly below the door, as now.
- Headings, icon grounds and words of the rows begin on one line, 20 dp from the edge. Only the bar is 16 dp from it.
- About 20 dp less empty space between the greeting and the door and around the line with the place, so that the whole bar with its button is seen without scrolling at 360 x 800 dp (three-button navigation). The door keeps its size. Touch targets stay at least 48 dp.

## 2. The door

- When the next prayer is on the next day, the small line says "Next prayer, tomorrow" / "পরের নামাজ, আগামীকাল", for TalkBack too. Tomorrow's Fajr in the door and today's Fajr beside it differ by a minute and look like a mistake.
- Nothing else changes. The light and the path follow `share` as now, also where the pictures show them a little brighter.

## 3. Goals of today

- "0 of 2 done" is quiet: 14 sp, `onSurfaceVariant`.
- Rings always stand in one line. Up to 4 fill the width as now. With 5 or more the line scrolls sideways and the next ring is seen partly, so that one knows there is more. The pointer of the bar follows its ring and is hidden while that ring is out of sight. The chosen ring is scrolled into sight. With letters larger than 1.3, keep the present rows.
- With fewer than 4 goals the last place is "Add": a thin dashed ring with a plus, clearly quieter than a goal. It opens the same page as now.
- The three dots leave the bar. A touch on the words in the bar opens the sheet with everything else (`GoalMore`); a long press on a ring does it too, as now. TalkBack names this action. Nothing that can be done today may get lost.
- A counter with a target over 10: the button says "Count" / "গুনি" and opens the counter page, because nobody presses +1 a thousand times here. Up to 10 it stays "+1". "+1" is then also in the sheet of the large counters.
- Counting, lock rules, `firstChoice` and the order of the user stay as they are.

## 4. Ramadan

- `RamadanToday` is shown from 60 days before the expected first day (now 10), every year, by the user's own calendar with his corrections. On 26 December 2026 it is therefore already there: 44 days.
- It is still shown on the 1st and 2nd of Shawwal and is gone on the 3rd. So `TOLD` becomes 2, and its test changes with this decision. Tests: 61 and 60 days before, last day, 1st, 2nd and 3rd of Shawwal, and the same in a second year.
- A plain row in the same form as Deen Focus: ground of 40 dp with a crescent, "44 days until Ramadan" / "রমজান আসতে ৪৪ দিন", below it "Expected February 8" / "সম্ভাব্য ৮ ফেব্রুয়ারি". The word "expected" always stays; that it depends on the moon stands on the page it opens. One day before, the existing words stay. During Ramadan nothing changes.

## 5. Deen Focus and shortcuts

- Both rows have the same height and a hairline between them that begins at the words.
- Invitation: "Goals first, then other apps" / "আগে লক্ষ্য, তারপর অন্য অ্যাপ", below it "Set up Deen Focus" / "দ্বীন ফোকাস চালু করুন". Closing it stays possible. The other states keep their words.
- Shortcuts have one word each, on one line: "Duas, Tasbih, Calendar, More" / "দোয়া, তাসবিহ, ক্যালেন্ডার, আরও". TalkBack keeps the full names. If a word does not fit, it breaks; it is never cut.
- The duas get their own icon, two open hands, as drawn in the HTML. The book belongs to the Quran only.
