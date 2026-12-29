# Implementation roadmap

States: Completed, In progress, Planned, Blocked, Requires approval. Each milestone is one commit with its tests.

## Checklist

| No. | Milestone | Risk | State |
| --- | --- | --- | --- |
| 0 | Backup, baseline, audit | None | Completed |
| 1 | B1: count every tap | Low: one transaction, no migration | Completed |
| 2 | B2: show reminders that Android delivers late | Low: only what is late changes | Completed |
| 3 | B3: open the app when a settings file is damaged | Low: only damaged files | Completed |
| 4 | B4: way back from an empty counter | None | Completed |
| 5 | U1, U2: rail on wide and low screens, whole names in the bar | Medium: the frame of all tabs | Completed |
| 6 | Correct the mention of WorkManager in `CLAUDE.md` | None | Requires approval |
| 7 | Morning and evening Adhkar, Duas | | Duas of the Quran done; the rest blocked: licensed source and scholar's review |
| 8 | Bengali names of the suras | | Blocked: checked list with a source |
| 9 | Adhan sound | | Done: one adhan comes with the app (CC0), others can be added from the phone |
| 10 | Backup with a password | | Completed |
| 11 | Hijri month view | | Completed |
| 12 | Fasting record | | Completed |
| 13 | Daily limit that counts use before midnight | | Requires approval: changes a lock rule |
| 14 | Quran recitation from files on the phone | | Requires approval, and a licence for any bundled file |
| 15 | Release: signing key, store accounts, developer registration | | Blocked: only the owner can do this |
| 16 | Real phone: TalkBack, alarms, compass, battery, lock on several makers | | Blocked: needs phones |
| 17 | Native review of the Arabic interface; comparison with the timetable of Bangladesh | | Blocked: needs people and the printed timetable |

## Order

Defects first, then layout. Everything after milestone 5 waits for the owner. If only one of these can be prepared, the Adhkar source is worth the most to readers.

## Rules for every milestone

A test that fails before the change where the change is about behaviour; all tests, lint and both releases afterwards; no migration without a test; a note in [CHANGELOG.md](CHANGELOG.md).
