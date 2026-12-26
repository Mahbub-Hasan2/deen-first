# Deen Focus: the app lock

"Deen Focus" is the name people see, "app lock" says what it is. The way it works was **not** changed: no rule, no waiting time, no way of opening. What changed is how it is explained and found.

## What it does

1. The user chooses goals that come first, and apps that wait.
2. When a chosen app is opened and a goal is still open, Deen First shows its own screen before it.
3. When the goals are done, the apps open as usual until midnight. Focus times, daily limits, focus at prayer times and the short pause apply on their own, if the user set them.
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
| Done | All first goals done | The apps are open now, until midnight. With focus times, prayer times or limits it says only that the goals are done |

With focus times, prayer times or limits one more line says that they still apply.

`FocusStateTest` covers all of them. Lock marks on Today appear only while the lock works, and follow the lock's own list. With a serious Khatm plan and a reading goal in the same unit only the larger one counts, so only that one is marked.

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
- Real blocking was not tested on a phone for this change; the code that blocks was not touched.
