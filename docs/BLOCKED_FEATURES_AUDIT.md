# Audit of the blocked features

Started from `main` at `b9afb92` on the branch `feature/blocked-features`. The working tree was clean, so there were no uncommitted changes to protect.
This page records what the code held **before** the work. What was done is in [IMPLEMENTATION_REPORT.md](IMPLEMENTATION_REPORT.md).

## The project

| Part | What is there |
|---|---|
| App | Android, Kotlin, Jetpack Compose with Material 3, one module, flavours `fdroid` and `play` |
| Layers | `content` (bundled texts), `data` (Room and DataStore), `domain` (pure rules), `ui`, `reminders`, `lock`, `widget`; dependencies made by hand in `DeenFirstApp` |
| Database | Room `user.db`, version 5, tested migrations 1 to 5; six DataStore files |
| Navigation | Navigation Compose; four tabs (Today, Quran, Amal, Progress); every other page opens from one of them |
| Design | Tokens and shared parts in `ui/theme` and `ui/components`; rules in [DESIGN.md](DESIGN.md) |
| Languages | English, Bengali, Arabic (right to left), all with the same strings, checked by a test |
| Limits that stay | No internet permission, no accounts, no trackers, no invented religious content |

## Status before the work

| Feature | Found in the code | Status | What stood in the way | Category |
|---|---|---|---|---|
| Morning and evening adhkar, duas | The user can tick own amal; no texts at all | Missing | Verified texts, permission to publish them, a qualified reviewer | B and C |
| Bengali sura names | Arabic, transliterated and English names from Tanzil for all 114; the Bengali interface shows the transliteration | Missing | A list with a named source and permission | B |
| Adhan audio | Prayer notifications with the phone's own sound | Missing | A recording with a documented licence | A and B |
| Password-protected backup | Readable JSON backup with full checks before a restore | Missing | Nothing outside the code | A |
| Hijri calendar | Today's calculated date and a shift of a few days | Partly there | Nothing outside the code | A |
| Fasting tracker | None. A prayer record shows how a private journal is built here | Missing | Nothing outside the code | A |

Category A: can be finished in code. B: needs content or permission from outside. C: needs a qualified scholar.

## Risks seen, and how they are handled

| Risk | Handling |
|---|---|
| A new table could damage existing data | The migration only adds a table; a test opens an old database and compares the old rows |
| A restore replaces data | The file is decrypted and checked completely first, then the user is asked, as before |
| Older backup files | Still accepted; tests cover them |
| Religious texts without a source | A test refuses any item without a source, a licence state and an honest review state |
