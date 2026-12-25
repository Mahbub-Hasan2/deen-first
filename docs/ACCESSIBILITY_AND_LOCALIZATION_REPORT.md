# Accessibility and languages

## Checked

| What | How | Result |
| --- | --- | --- |
| Contrast | `ColorContrastTest`, six schemes | Text at least 4.5, controls at least 3 |
| All texts in English, Bengali and Arabic | `StringParityTest` | Complete |
| Right to left | Today and the lock page drawn in Arabic and looked at | Order, door, arrows and lines turn |
| 320 dp wide | Today, lock, prayer, Amal | Nothing cut |
| Letters at 160 % | Today, prayer, Amal at 320 dp | Nothing cut after the changes below |
| Light and dark | Today, lock, Amal | Both looked at |

## Fixed on the way

- With large letters the method of the prayer times was pressed into a narrow column. It now has its own line.
- "More" uses one column with large letters or on narrow screens.
- The steps on the lock page were numbered 1, 3, 2 when a permission was missing. The numbers now follow the order.
- Suggestions on the Amal tab touched each other with large letters.

## In the code

Headings are marked as headings. Rows are read as one. A row with a switch turns as a whole. Every icon that can be touched has a name, for example "Edit: Istighfar". A state is always written in words, never only by colour or by the door.

## Open

- TalkBack was not used: there is no phone or emulator here.
- The Arabic and Bengali texts need a native reader.
- Landscape and tablets were not drawn again for this change.
