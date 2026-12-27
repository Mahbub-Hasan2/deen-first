# An Amal shared out over the five prayers

Asked for by the founder on 27 December 2026. Example: 5000 Durood a day are hard to finish at once, so 1000 are due after each prayer has begun, and the app lock follows these parts. It builds on `design/amal-v3`. Pictures: 01 the form, 02 the page, 03 the lock screen (its look is not changed, only its words; no tick stands before the last line).

## 1. The rule

An Amal has a new choice: **any time** (as now, and the default) or **shared over the five prayers**.

- Only for counters with a daily goal of 5 or more. Yes/no Amal cannot be shared.
- Part k of 5 ends at `ceil(target * k / 5)`. 5000 gives 1000 each; 33 gives 7, 7, 6, 7, 6.
- `due(now)` is the end of the last part whose prayer time has begun today: 0 before Fajr, `ceil(target / 5)` from Fajr, and so on up to the whole goal from Isha.
- **The lock is satisfied by this Amal as long as `count >= due(now)`.** There is one count for the day, as now, and nothing is stored per part. Everything else follows from it:
  - Who reads more than a part is ahead: 3000 at Fajr cover Dhuhr and Asr too, and the lock does not return before Maghrib. All 5000 at Fajr: open for the whole day.
  - A part that was not finished is added to the next one. Nothing is lost and nothing is called missed.
  - When the next prayer time begins and the count is below the new `due`, the lock applies again at once.
- The day starts at midnight, as everywhere in the app (C31). After midnight the new day has no part due until Fajr. What was left of Isha ends at midnight, as every goal does now.
- Sunrise is not a prayer: the part of Fajr stays due until it is done.
- If a prayer time falls after midnight or cannot be calculated, its part is due together with the one before it, or, for Fajr, from midnight.
- Prayer times are those of the app: the user's place, method, school and own corrections. On Friday Dhuhr as usual. Use `prayersAround` and the existing models; calculate once for a day and its settings, not every second.
- Other goals that come first (Quran, a serious Khatm plan, Amal at any time, make-up Amal) work as now. An app opens only when nothing that is due is left. Focus times, prayer focus, limits and the short pause also stay as they are.
- Modes, "open anyway", emergency unlock and the apps that can never be blocked do not change.

## 2. Without prayer times

- Without a place, "shared" cannot be chosen: the field says "Needs your place for the prayer times" and leads to the place settings.
- If the place is removed later, a shared Amal is treated as "any time": the whole goal is due. The lock never gets softer by itself. Say so before the place is removed, if such an Amal belongs to the lock.

## 3. Softer or stricter

For an Amal that belongs to the lock (`RuleChanges.softer`):

- any time to shared: **softer**, because less is due early. In Balanced and Strict it waits like every softer rule.
- shared to any time: stricter, applies at once.
- A smaller goal, no lock, another kind: softer, as now.

## 4. Storage

- `AmalEntity` gets one new column with a default that means "any time", with a migration from the present version of the database and a test of it. No existing row, log or setting may change.
- `Change.amal` writes the choice as text; `Change.amalOf` reads older waiting changes without it as "any time".
- Backup: the new field is written and checked. Older backups without it are restored as "any time". A wrong value is refused, like the others.
- `LockItem` and `LockStatus` for a shared Amal carry the progress of what is due now. `LockStatusSource` must give a new state at every prayer time, also while the app is closed, and when the clock, time zone, place or method changes.
- `allGoals`, `asked`, the calendar, Progress and make-up Amal keep counting the whole daily goal.

## 5. The form (01)

- After the daily goal: "How will you read it?" / "কীভাবে পড়বেন?" with two equal choices:
  - "Any time" / "যেকোনো সময়", "Through the day, as you like" / "সারা দিনে নিজের মতো"
  - "Shared over 5 prayers" / "৫ ওয়াক্তে ভাগ", "A little at each prayer" / "প্রতি ওয়াক্তে একটু একটু"
- If shared: the five parts with their real numbers, which follow the goal while it is typed, and "What you read early counts for the next prayers." / "আগে বেশি পড়লে সেটা পরের ওয়াক্তের ভাগে যোগ হয়ে যায়।"
- Below the switch for the lock, when both are chosen: "Locks when a prayer time begins, opens until the next one when that part is done." / "ওয়াক্ত শুরু হলে লক, ওই ভাগ শেষ হলে পরের ওয়াক্ত পর্যন্ত খোলা". With other goals in the lock add: "Your other goals come first too."
- This is a personal plan. Nothing may suggest that a number or a time is prescribed.

## 6. The page Amal (02)

- The arch shows the first part that is not finished: "Durood, Dhuhr part", count within the part, "of 1000". The 33 beads show this part.
- Below the buttons the five prayers as on Today: finished part a filled tick, part shown now a ring with a dot, others a thin ring. They are about parts of this Amal, not about prayers prayed; TalkBack says "Dhuhr part, 420 of 1000". They do nothing when touched.
- When a part is finished, all beads light up once, then the next part stands there. If its time has not begun, a quiet line says "Ahead: Asr part" / "এগিয়ে রাখছেন: আসরের ভাগ". Counting never stops and never waits.
- In the list: "1420/5000 in the whole day" / "সারা দিনে ১৪২০/৫০০০". It is done only when the whole goal is reached.
- The counter page shows the same.
- The green top is 516 dp high for a shared Amal. At 360 x 800 dp the first row of the list is still seen.

## 7. Today, lock page, lock screen, widget, reminders

- Goals on Today: while something is due, the part ("Dhuhr part 420/1000"); otherwise "Next part at Asr, 2:33" with the ring of the whole day. The lock mark only while something of it is due.
- `FocusState` done: "Done for now. The next part begins at Asr, 2:33." and never "until midnight" while parts are to come. The tile on Today: "Open until Asr" / "আসর পর্যন্ত খোলা".
- Lock screen (03): "Dhuhr part, 580 left" / "যোহরের ভাগ, আর ৫৮০" and "Then open until Asr, 2:33" / "এটা হলে আসর, ২:৩৩ পর্যন্ত খোলা". If parts were left over: "3 parts together, 2580 left". If the count is so far ahead that the next lock is later, name that time. Only promise "open" if nothing else holds the app.
- Half a minute before the lock returns because of a new part, the short notice that exists now (`warnBeforeEnd`) is shown, once, if a chosen app is in front.
- The existing reminder of an Amal stays one time a day. `ReminderScheduler`, widget and `nextGoal` name the part that is due.
- No guilt anywhere: no "missed", no "late", no red.

## 8. Tests

- `due` at every border: one second before and at each prayer time, midnight, 5, 6, 33, 100, 5000 and 99 999.
- Ahead by one part, by three parts and by the whole day; behind by one and by three parts; undo below a border locks again.
- With and without other goals; paused; no place; place changed and removed; Isha after midnight; change to and from summer time; time zone changed during the day.
- Softer and stricter in all three modes; a waiting change from an older version.
- Migration, backup old and new, wrong backup.
- `LockStatusSource` gives a new state at a prayer time without the app being opened.
