# Design system: tokens and components

The rules and the reasons are in [DESIGN.md](DESIGN.md). This page is the short list for building.

## Colours (`ui/theme/Color.kt`)

The approved design is in [`design/SPEC.md`](../design/SPEC.md). Light, then dark:

| Token | Light | Dark | For |
| --- | --- | --- | --- |
| `background`, `surface` | `#FFFFFF` | `#0D1B16` | Every page |
| `surfaceContainerLow` | `#EFF4EC` | `#1B3328` | The tonal ground: tabs, tiles, icons, second buttons |
| `surfaceContainerHighest` | `#E1EADC` | `#274235` | Track of a ring or a bar |
| `outlineVariant` | `#E6ECE3` | `#22392E` | Hairlines, decoration only |
| `tertiary` | `#7A5420` | `#FFE7B3` | Sunrise |
| `deepGround()` | `#0A4635` to `#0A6B4F` | `#0F4A39` to `#0B3B2E` | The one deep panel of a page (`DeepPanel`) |
| `doorSkyOf()` | the same | the same | The skies of `tallDoor()` and the widget |
| `skyOf()` | the same | the same | The sky of Today |
| `LightCard`, `DarkCard` | `#F1F5EF`, chosen `#FFFFFF` | `#16291F`, chosen `#23402F` | The card of goals and the tile of the lock |
| `LightEvening`, `DarkEvening` | `#0A2D3B` to `#0A4B3A` | `#0F3A4A` to `#115A46` | The tile of Ramadan |

Gold means light: the door, the sun, the next prayer. It is never a button. The reader and the page of the app lock keep colours of their own. `ColorContrastTest` checks every colour scheme, and the skies for every place of the sun.

## Letters (`ui/theme/Type.kt`)

| Role | Size / line | For |
| --- | --- | --- |
| display | 64, 48, 42 | Counter, the next prayer |
| headline | 30, 27, 25 | Name of a sura, state of the lock |
| title | 21, 17, 15 | Name of a page, small headings |
| `section`, `rowName` | 18, 16 | The heading of a group, the name of a row |
| body | 17, 15, 14 | Text |
| label | 16, 14, 14 | Buttons, tabs |

Bengali and Latin: Anek Bangla. Arabic interface: the phone's font. Quran and sura names in Arabic: the Mushaf font only, 22 sp on Today, 44 sp above the open book, 30 sp on a tile, 24 sp in a list.

Anek keeps room for Bengali signs above and below every text. `snug()` leaves it out, so that a name and the line under it stand as close as in the drawings; other languages keep the height of their font.

## Distance and size

Edge 20, inside a surface 20, between groups 24, between related surfaces 12 dp. Width at most 640 dp. Corners 28 dp for panels, 20 dp for tiles, 12 dp for the ground of an icon, fully round for buttons and tabs. Rows are at least 64 dp high. Buttons 52 dp, everything else that is touched at least 48 dp. Icons 24 dp alone, 22 dp in an `IconMark`, 16 dp beside a name.

## Components

| Need | Component | States |
| --- | --- | --- |
| Things that belong together | `Group`, `RowLine` | |
| A row | `LineItem`, `SwitchRow`, `ChoiceRow`, `ValueRow`, `AdjustRow` | on, off, disabled |
| The next prayer and the five of the day | `TodaySky`, `PrayerRow` | no place, times only, marks, as a list |
| The goals on Today | `TodayGoals`: one card, one action | open, done, resting, chosen, asked for by the lock |
| State of the lock | `TodayTiles` (Today), the panel in `FocusHome.kt` (its page) | off, no app, no permission, no goal, open, done |
| Finding a feature | `MoreToFind` | four, all; fewer columns with large letters |
| Share of something | `Bar`, `Ring`, `Door` | |
| A page about a time of day | `tallDoor()`: prayer times, Suhoor and Iftar | |
| A count | `CountDoor` | counting, reached |
| A month | `MonthGrid`, `MonthLegend` | today, chosen, full, some, still to come |
| The app itself | `AppMark`, never a door | |
| Something to write, to pull, to switch | `FormField`, `LightSlider`, `OnOff`, `ReminderRow` | focused, on, off |
| A few short choices | `Chips`, `Pills`, `Tabs` | chosen |
| Main, second and quiet action | `MainButton`, `SideButton`, `QuietButton` | |
| A state worth knowing | `Notice`, `EmptyState` | |
| Questions | `FormSheet`, `ChoiceSheet` | |
| More about one thing | `DetailSheet` with `SheetTitle` | |

Every page has at most one filled button in view that is the next step.
