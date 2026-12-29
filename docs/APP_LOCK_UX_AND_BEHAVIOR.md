# Deen Focus: the app lock

"Deen Focus" is the name people see, "app lock" says what it is. The way it works was **not** changed by the new design: no rule, no waiting time, no way of opening. Since then the founder decided one change of the rules: an Amal can be shared over the five prayers, and a typed number counts for the lock only in part (both below).

## What it does

1. The user chooses goals that come first, and apps that wait.
2. When a chosen app is opened and a goal is still open, Deen First shows its own screen before it.
3. When the goals are done, the apps open as usual until midnight, or until the next part of a shared Amal is due. Focus times, daily limits, focus at prayer times and the short pause apply on their own, if the user set them.
4. Phone, SMS, Settings, the launcher and emergency calls can never be chosen.
5. In Balanced and Strict mode, a softer rule applies only after the waiting time that the user chose. This also covers switching a goal off on the lock page.

## What it says (`domain/FocusState.kt`)

The first line that is true is shown, on Today and on its page alike.

| State | When | Said on the page of Deen Focus |
| --- | --- | --- |
| Off | Switched off | Never set up: the introduction and three steps. Set up before: its page with the switch off and "no app is held back" |
| No app | On, nothing chosen | Not working yet, with the list of steps |
| No permission | On, Android's permission missing | Not working yet, no app is held back, with the list of steps |
| No goal | On, but nothing comes first today | On, no app waits for a goal |
| Open | A first goal is open | What is missing until the apps open, and how many goals are done |
| Done | All first goals done | The apps are open now, until midnight or until the next part of a shared Amal. With focus times, prayer times or limits it says only that the goals are done |

With focus times, prayer times or limits one more line says that they still apply.

`FocusStateTest` covers all of them. Lock marks on Today appear only while the lock works, and follow the lock's own list. With a serious Khatm plan and a reading goal in the same unit only the larger one counts, so only that one is marked.

## An Amal shared over the five prayers (`domain/AmalParts.kt`)

Decided by the founder on 27 December 2026; the whole rule is in `design/amal-split/SPEC.md`.

- Part k of 5 ends at `ceil(goal * k / 5)`. What is due is the end of the last part whose prayer time has begun: nothing before Fajr, the whole goal from Isha.
- The lock is satisfied by this Amal as long as its count for the lock is not below what is due. There is one count for the day; nothing is stored per part. Whoever is ahead stays open for longer, what is left over is added to the next part, and at midnight the day ends as for every goal.
- The state changes by itself at the prayer time (`LockStatusSource`), also when the clock, the time zone, the place or the method changes. Half a minute before, `warnBeforeEnd` tells it once if a chosen app is in front.
- Without a place, or where the times cannot be calculated, the lock is never softer: the whole goal, or the part together with the one before, is due.
- From "any time" to "shared" is a softer rule and waits in Balanced and Strict; back is stricter and applies at once.
- Every place names the part ("Dhuhr part, 580 left"). "Open until Asr, 2:33" is promised only when no focus time, prayer time or limit may hold the app. While parts are to come nothing says "until midnight".

## A number that is typed (`domain/HandReading.kt`)

No app can know whether someone has read. A typed number only must not be a quick way to open the lock, and nobody is accused.

- After "I am starting now" at most one counts for the lock for each second of reading time. Taken off are the time in which a chosen app was in front (asked for once at the end, nothing of it stored), everything beyond two hours, and everything before midnight. The time is measured with the clock that runs since the phone was started.
- "I have already read": in Gentle it counts for the lock after a question, in Balanced and Strict it does not, which the page says before.
- The number always goes into the day. What does not count for the lock is stored beside it (`AmalLogEntity.aside`); only the lock looks at the difference.

## The pages (`ui/lock/`)

- **Set-up** (`SetupPages.kt`): what comes first, which app waits, permissions. Which one opens is decided in `domain/FocusSteps.kt`. Someone who has chosen an app has begun and goes on at the first missing step.
- **Home** (`FocusHome.kt`): the switch, the goals on a line with the door and the apps, the rules, and tiles for the optional ones. Changes that are still waiting stand directly below the panel. A lock at an app is drawn only while a goal is open; while only times or limits may hold it, the picture shows neither "open" nor "locked".
- **Extra rules** (`RulesPage.kt`): prayer times, focus times, the short pause, daily limits. Switching focus times or limits off removes them, so the page asks first. In Balanced and Strict this waits like every softer rule.
- **The lock screen** (`GateScreen.kt`): the next goal in the door and one button for it. A reading goal opens the reader, a counted one its counter, one that is only ticked opens Today: nothing is marked by itself. The ways to open are exactly those of `LockRules.options`. For a focus time, a prayer time or a used-up limit the door has no goal and no light.
- **The preview** uses the same screen, is marked as a sample, and all of its buttons only close it.

The goals can be switched here. Each switch is the same setting as in the goal's own form.

## Permissions

Usage access (to see which app is in front) and display over other apps, or the optional reliable mode in the F-Droid build. They are asked for one after the other; each says what it is for before the button. The app never opens them on its own. Later they are found under "Permissions" at the end of the page.

## Limits

- Some phones stop apps in the background. The page says so and leads to the battery setting.
- Real blocking was not tested on a phone for the new design, nor for the shared Amal and the typed number. Both are covered by tests on the computer only.
- While the phone sleeps nothing runs, so that a part may be noticed up to 20 seconds late when it wakes.
