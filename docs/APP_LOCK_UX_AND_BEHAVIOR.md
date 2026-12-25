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

| State | When | Said |
| --- | --- | --- |
| Off | Switched off | No app is held back |
| No app | On, nothing chosen | Not working yet |
| No permission | On, Android's permission missing | Not working yet, no app is held back |
| No goal | On, but nothing comes first today | On, no app waits for a goal; other rules still apply |
| Open | A first goal is open | How many are done, which is next, how many apps wait |
| Done | All first goals done | Goals hold nothing back until midnight; other rules still apply |

`FocusStateTest` covers all of them. Lock marks on Today appear only while the lock works, and follow the lock's own list. With a serious Khatm plan and a reading goal in the same unit only the larger one counts, so only that one is marked.

## The page

The door and the state, the switch, "How it works" in four sentences (open while the lock is off), then the steps: what comes first, permissions, apps. Once the permissions are given, they move to the end of the three. Mode, pause and focus times follow.

The goals can now be switched here. Each switch is the same setting as in the goal's own form.

## Permissions

Usage access (to see which app is in front) and display over other apps, or the optional reliable mode in the F-Droid build. Each says what it is for before the button. The app never asks for them on its own.

## Limits

- Some phones stop apps in the background. The page says so and leads to the battery setting.
- Real blocking was not tested on a phone for this change; the code that blocks was not touched.
