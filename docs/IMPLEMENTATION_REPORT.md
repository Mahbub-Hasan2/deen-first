# Report: the blocked features

Branch `feature/blocked-features`, from `main` at `b9afb92`. What was there before: [BLOCKED_FEATURES_AUDIT.md](BLOCKED_FEATURES_AUDIT.md). Tests: [TESTING_AND_VALIDATION_REPORT.md](TESTING_AND_VALIDATION_REPORT.md).

| Feature | Category | Now |
|---|---|---|
| Password-protected backup | A | Done |
| Hijri calendar | A | Done |
| Fasting record | A | Done |
| Adhan | A and B | Player, choice, volume and prayer times done. No recording is bundled; the user adds one |
| Bengali sura names | B | Done with a CC0 list; spelling not reviewed |
| Duas from the Quran | C | Page and states done; shown as not yet reviewed |
| Adhkar from the hadith | B and C | References listed for a scholar; nothing in the app |

## Protected backup

- The file is encrypted with AES-256-GCM. The key is made from the password by PBKDF2-HMAC-SHA256 with 600 000 rounds and a random salt. Both are Android's own cryptography.
- A wrong password and a damaged file are told apart, and each has its own message.
- The password is typed twice, is never stored or logged, not even in the saved state of the page. **A forgotten password cannot be recovered**; the page says so.
- The file is decrypted and checked completely before the app asks whether to replace the data. Backups of earlier versions, without a password, are still read.
- The page lists what a backup holds. The prayer and fasting records are chosen separately.

## Hijri calendar

Month by month, with Arabic and local month names and the Gregorian day beside each. Today is marked. The correction of the date is the one that already existed. The page says that the dates are calculated and that the announcement in your country counts. Opened from the date on Today, from Settings and from Progress; there is no new tab.

## Fasting record

Each day can be marked as Ramadan, make-up, voluntary, other, or "to make up later", changed, and cleared. Nothing is filled in by the app, and an empty day is not called missed. Months, years and earlier Ramadans are summed up. The user can enter how many fasts are left from earlier years.

## Adhan

- The user adds recordings from the phone, tries them (play, pause), chooses one, and another for Fajr if wanted, and sets the volume.
- At a prayer time the recording plays with a notification that stops it. It stays silent on silent or vibrate, in Do Not Disturb, in the quiet hours, during a call, and when Android brings the alarm more than three minutes late. Then the ordinary notification comes, so no prayer goes unannounced.
- It needs Android's permission for exact alarms; the page explains why.
- New permissions: `FOREGROUND_SERVICE_MEDIA_PLAYBACK` and `WAKE_LOCK`. Android grants both without asking. Internet access is still not requested.
- For the Play Store, the use of this kind of service has to be declared in the console.

## Data

The database goes from version 5 to 6. The step only creates two tables; no existing row is touched, and a test opens a version 5 database to prove it. Settings only gain new keys.

## Decisions

- The adhan plays with alarm volume, because Android 17 restricts other sounds from the background.
- Hadith texts were not copied: the origin of the only complete data set found is not licensed clearly.
- In the Bengali interface the English meaning of a sura is no longer shown beside its Bengali name.

# Report: prayer times, Hijri dates and Ramadan

Branch `feature/prayer-ramadan-accuracy`, from `main` at `52080f9`.

| Part of the request | Now | Details |
|---|---|---|
| Accuracy of prayer times | Checked and improved | [PRAYER_TIME_ACCURACY_AUDIT.md](PRAYER_TIME_ACCURACY_AUDIT.md) |
| Official timetables, synchronisation | Not built; needs a decision of the owner and a source | [ONLINE_OFFLINE_SYNC_ARCHITECTURE.md](ONLINE_OFFLINE_SYNC_ARCHITECTURE.md) |
| Hijri dates | Done, without official announcements | [HIJRI_CALENDAR_ACCURACY.md](HIJRI_CALENDAR_ACCURACY.md) |
| Ramadan, Suhoor, Iftar, reminders | Done | [RAMADAN_FEATURES_REPORT.md](RAMADAN_FEATURES_REPORT.md) |
| Precise location permission | Left out on purpose | [LOCATION_AND_PRIVACY_REPORT.md](LOCATION_AND_PRIVACY_REPORT.md) |
| Backup, fasting record, Hijri month view, adhan, sura names | Were done in the step before; the backup now also holds the new settings | Above |
| Adhkar and duas | Unchanged; they wait for a scholar and a publisher | [ISLAMIC_CONTENT_VERIFICATION.md](ISLAMIC_CONTENT_VERIFICATION.md) |

The database was not changed. Settings only gain new keys.

## Added: sources by region

A profile per country, "Based on" and "Why these times?" below the times, a settings page, and a comparison of methods: [REGIONAL_PRAYER_SOURCE_SYSTEM.md](REGIONAL_PRAYER_SOURCE_SYSTEM.md). The difference from Google is explained in [GOOGLE_TIME_COMPARISON.md](GOOGLE_TIME_COMPARISON.md), the ministry of Qatar in [QATAR_PRAYER_PROFILE.md](QATAR_PRAYER_PROFILE.md), all comparisons in [PRAYER_SOURCE_VALIDATION.md](PRAYER_SOURCE_VALIDATION.md). 

## Added: updates from the internet

The founder decided on 25 December 2026 that the app may read corrections when there is internet: announced first days of Hijri months, and published differences of prayer times. So that nobody has to enter every month by hand, it also reads Google's public holiday calendar of the country. How, and its limits: [ONLINE_OFFLINE_SYNC_ARCHITECTURE.md](ONLINE_OFFLINE_SYNC_ARCHITECTURE.md).
