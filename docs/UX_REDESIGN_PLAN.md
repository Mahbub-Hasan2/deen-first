# UX plan

This plan was followed by a larger redesign in December 2026; where they differ, [UI_UX_IMPLEMENTATION_REPORT.md](UI_UX_IMPLEMENTATION_REPORT.md) holds.

The rules of the design are in [DESIGN.md](DESIGN.md). This plan says what the review found and what follows from it.

## Outcome

No redesign is recommended. The screens were redrawn recently, the owner looked at the result on a phone and accepted it, and the review found no reason to start over. What is left are details at the edges: wide screens, low screens and very large letters.

## What was reviewed

Drawn in tests and looked at: Today, Quran, Amal, Progress, Settings, Reminders, App lock and the lock screen, in light and dark, in Bengali, English and Arabic, at 320, 360 and 840 dp, in landscape and with letters at 200 %.

| Area | Judgement |
| --- | --- |
| Hierarchy | Clear: one main action per screen |
| Consistency | Same groups, rows, buttons and distances everywhere (`ui/components`) |
| Colour | Calm; no red, no gold, contrast tested |
| Right to left | Mirrored correctly, numbers and arrows included |
| Empty states | Say what to do next |
| Quran page | Text first, controls hidden while reading |
| Navigation in landscape and on tablets | Weak (U1) |
| Letters at 200 % | Usable, but names in the bottom bar are cut (U2) and the top of Today is very high (U3) |

## The palette

The brief suggests Deep Emerald `#123D32`, Emerald `#1E7658`, Soft Sage `#A8D5B5` and Warm Background `#F6F7F1`, and allows refining them. The app has `#0B3B2E`, `#0A6B4F`, `#8FD9BC` and `#F4F7F3`: the same four roles in nearly the same tones, already tested for contrast in both themes. Changing them would be hardly visible and would touch the icon, the widget and the store pictures, so they stay.

## Changes

1. **Navigation beside the page** (U1). On screens at least 600 dp wide, the four tabs stand in a rail at the start edge, as the [guidance for adaptive navigation](https://developer.android.com/develop/adaptive-apps/guides/build-adaptive-navigation) describes for wide windows. Phones held in landscape get it too: that guidance keeps the bar there by default, but the [Material 3 guide for Compose](https://developer.android.com/develop/ui/compose/designsystems/material3) names a rail for them, and height is what they lack. Phones held upright do not change.
2. **Whole names in the bar** (U2). The names in the bar grow with Android's setting up to 130 %, as far as four of them fit; the icons and the spoken names stay.
3. **Top of Today with very large letters** (U3). Left as it is: it only scrolls, and shrinking text that someone asked to be large would be wrong.

## For later

- Two columns on tablets for Today and Progress. Few readers use tablets, so this waits for a request.
- A check of the Quran page by people who read from a Mushaf every day. No reliable study on this was found, so their judgement counts more than ours.
