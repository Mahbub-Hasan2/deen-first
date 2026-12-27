# Counter: buttons out of the way, and pulling the sheet down

Asked for by the founder on 27 December 2026, after using the built counter. Pictures are 360 x 800 dp, the HTML beside each is the exact source. This goes before `design/amal-v3` and `design/amal-split` where they differ. All else there stays.

**Why:** the whole green counts. A button in the middle of it gets touched by mistake.

## 1. Places of the buttons

- **Small counter (01):** "In hand" moves into the head, before "Full screen" and the settings. "Undo" stays at the lower left. Nothing is at the right of the white button; a touch there counts.
- **Large counter (03):** "Undo" and "In hand" both stand in the head, at the end side, 48 dp each. "In hand" is the last one, "Undo" before it. Below the head there is only the white button, and everything there counts. The arch uses the room that becomes free.
- The head does not count, and neither do the 8 dp below it, so that a touch beside an icon does nothing.
- "Undo" is off (pale) at 0. It takes away one, with its own short vibration so that it can be told from counting. A long touch on an icon shows its name; TalkBack reads "Undo, take one away" and "In hand".
- The same for the counter of make-up prayers, which has no "In hand". While reading in hand its own buttons stay as they are now.

## 2. Pulling (02)

- The sheet "Today's Amal" gets a small handle (36 x 4 dp). Who pulls the sheet down, at the handle, the title or anywhere on it, makes the counter larger. **It follows the finger:** arch, beads, number and white button grow with it, the lower navigation goes away towards the end.
- Let go after a quarter of the way, or with a quick pull down: it opens fully. Otherwise it goes back. About 300 ms, without bouncing; at once if animations are off.
- Only when the page is scrolled to its top. If it is scrolled down, the same finger first scrolls to the top, and a new pull is needed to make it large.
- Back to small: pull up from the handle at the bottom of the large counter, or the back arrow, or the phone's back key. The pull up begins only in the lowest 72 dp; a touch without a pull counts there too.
- "Full screen" does the same as the pull, with the same movement. It stays, for TalkBack and for everybody who does not find the pull.
- Nothing is pulled when no counter stands in the arch (all done, or only yes/no Amal).
- It is the same counter before, during and after: the count, a running reading in hand and the part of the prayer time do not change. A pull never counts one, and a count is never lost, also with quick touches of two thumbs.
- After opening for the first time the handle may move down 6 dp and back once, to show that it can be pulled. Once ever, not with animations off.

## 3. Check

- Tests: pull below and above a quarter, quick pull, pull while scrolled down, pull up, back key; a pull does not count; 50 quick touches all count, also at the places where the two buttons were; undo at 0; a touch beside an icon in the head does nothing.
- Large letters 200 %, landscape (buttons in the head there too), Arabic (head mirrored), dark theme, make-up counter, Amal in five parts, reading in hand.

Not drawn: dark theme, landscape, Arabic, five parts and reading in hand.
