# Design system: tokens and components

The rules and the reasons are in [DESIGN.md](DESIGN.md). This page is the short list for building.

## Colours (`ui/theme/Color.kt`)

Audit first: the emerald family was kept, because it was already tested and is what people know. One colour was replaced and four quiet tones were warmed. No new colour was added.

| Token | Before | Now | Contrast |
| --- | --- | --- | --- |
| Page | Mist `#F4F7F3` | Ivory `#F8F5EC` | Ink 14.7, Emerald 6.0 |
| Sage ground (`secondaryContainer`) | `#DDECE5` | `#E1EADC` | Emerald 5.3 |
| Tracks (`surfaceContainerHighest`) | `#E3EBE7` | `#E8EADF` | tested as control |
| Lines (`outlineVariant`) | `#DAE4DF` | `#E2E3D7` | decoration only |
| Emerald, Deep, Mint, Glow, Gold, Date | | unchanged | |

Gold means light: the door, the sun, the next prayer. It is never a button. The dark theme is unchanged. `ColorContrastTest` checks all six colour schemes.

## Letters (`ui/theme/Type.kt`)

| Role | Size / line | For |
| --- | --- | --- |
| display | 64, 48, 38 | Counter, the next prayer |
| headline | 32, 28, 24 | Name of a sura, state of the lock |
| title | 21, 17, 15 | Parts, rows, small headings |
| body | 17, 15, 14 | Text |
| label | 16, 14, 12 | Buttons, tabs |

Bengali and Latin: Anek Bangla. Arabic interface: the phone's font. Quran and sura names in Arabic: the Mushaf font only, 32 sp on Today, 38 sp on the Quran tab.

## Distance and size

Edge 16, inside a surface 20, between groups 24, between related surfaces 12 dp. Width at most 640 dp. Corners 22 dp for surfaces, fully round for buttons. Buttons 52 dp, everything else that is touched at least 48 dp. Icons 24 dp alone, 22 dp in an `IconMark`, 16 dp beside a name.

## Components

| Need | Component | States |
| --- | --- | --- |
| Things that belong together | `Group`, `RowLine` | |
| A row | `LineItem`, `SwitchRow`, `ChoiceRow`, `ValueRow`, `AdjustRow` | on, off, disabled |
| A goal on Today | `GoalLine`, `DoneLine` | open, done, resting, first |
| State of the lock | `FocusPanel` (Today), `FocusHead` (its page) | off, no app, no permission, no goal, open, done |
| Reading | `QuranCompanion` | nothing read, open, done, paused |
| Adhkar | `AdhkarPreview` | not on the list, open, done |
| Finding a feature | `MoreToFind` | four, all; one column with large letters |
| Share of something | `Bar`, `Ring`, `Door` | |
| Main and second action | `MainButton`, `SideButton` | |
| A state worth knowing | `Notice`, `Tag`, `EmptyState` | |
| Questions | `FormSheet`, `ChoiceSheet` | |

Every page has at most one filled button in view that is the next step.
