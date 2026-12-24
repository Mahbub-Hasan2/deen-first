# Design system

Deen First puts the user's own Quran and Amal goals for the day before the apps they chose. The design has one job: to make that order clear, and then to get out of the way.

## The door

The mark of the app is a door with a pointed arch (`ui/components/Door.kt`). Light rises in it as the goals of the day are done. It appears where the order matters: on the lock screen, in the counter, in the first steps, on About and as the app icon.

- It shows how far the user's own list is. It never measures worship, and no text may suggest that it does.
- It is a shape, not calligraphy. Quran text is never used as decoration.

## Today

The first screen answers two questions and nothing else: when is the next prayer, and what is left of today's goals.

- The top is a sky (`ui/today/Sky.kt`) that follows the calculated prayer times: night, dawn, day, afternoon and dusk. It never asks for anything.
- Below it is one list without cards. Every goal has a ring, a name and at most one button. Only reading has a filled button.
- A small lock beside a name means that the goal opens the chosen apps. The line under the title says it in words.

## Icon and opening

The app icon is a door that stands open at night: two leaves with an eight-pointed star, golden light falling on the way in, and the moon. Most icons are one flat shape; this one is a place to enter. Gold is kept for this door and is used nowhere as a button.

- Opening the app from its icon shows the same door on a dark wall; it opens and Today appears through it (`ui/components/Opening.kt`). It takes under a second, waits for nothing else, and does not come after a notification or the lock screen.
- The sun or moon on Today rises once. A ring springs a little when its goal is reached. Nothing else moves by itself.
- `ic_splash.xml` and `Opening.kt` must keep the same door size.

## Settings

Every row has an icon on its own colour (`Badge`) and says what it is set to now. The things people change most come first: Quran goal, app lock, reminders, prayer times. A setting that also exists elsewhere uses the same editor in both places.

## The short pause

Someone may switch on a pause of five seconds before their chosen apps open, also after the goals are done. It is off until they do.

- It comes only when an app is opened, never during use, and not again within ten minutes.
- "Not now" works at once and is the filled button. "Open" becomes available after the five seconds.
- Nothing is counted or judged. The question "why" stays optional.

## Colours (`ui/theme/Color.kt`)

| Name | Value | Used for |
| --- | --- | --- |
| Deep | `#0F3A47` | Lock screen, panels |
| Teal | `#0B6B64` | Actions and progress in the light theme |
| Aqua | `#8ED3C7` | Actions and progress in the dark theme, frame of the door |
| Mist | `#F3F7F7` | Light background |
| Glow | `#FFE7B3` | The sun, the light in the door, the next prayer |
| Date | `#7A5420` | Waiting changes, lock goals |

There is no red, also not for errors. A state is always written in words too. `ColorContrastTest` checks every pair for WCAG AA.

## Letters (`ui/theme/Type.kt`)

- Bengali and Latin: Anek Bangla, one family for both scripts.
- Arabic interface: the phone's own Arabic font.
- Quran: Amiri Quran only. The Quran text and the lines of the Mushaf page are content and are never restyled.

Lines are higher than Material's defaults, because Bengali and Arabic have signs above and below the letters.

## Building a screen

- `SubScreen` for every page behind the tabs, `Group` for things that belong together, `LineItem` / `SwitchRow` / `ChoiceRow` / `ValueRow` / `AdjustRow` for rows, `RowLine` between them.
- `tight()` between a name and the smaller words under it; the font itself leaves room there.
- `Tabs` for two or three pages beside each other.
- `GoalLine` for a goal of today, `Chips` for a few short choices.
- `MainButton` for the one main action, `SideButton` beside it, `Notice` for something worth knowing now, `Tag` for a short state, `EmptyState` for a page without anything yet, `FormSheet` for a form.
- `Space` has the distances: 16 dp to the edge of the screen, 20 dp inside a group, 24 dp between groups, at most 640 dp wide.
- Touch targets are at least 48 dp. A row with a switch turns as a whole.
- Motion only answers what the user did, and is short. The Quran page has none beyond turning it.

## Words

Say what something does. No blame, no streaks that can be lost, no earning of minutes, no upgrades and no urgency.
