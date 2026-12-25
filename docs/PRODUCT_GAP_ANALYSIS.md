# Product gap analysis

What could be added, and whether it should be. The aim of the app stays the same: help people put their deen first in the day, quietly and privately. A feature is not added because other apps have it.

Each idea was judged by use to the reader, fit with the aim, overlap with what exists, effort and upkeep, privacy, authenticity and speed. **Fit** below is the outcome of all of these.

## What others do

- [Al-Azan](https://f-droid.org/en/packages/com.github.meypod.al_azan) shows that prayer times, adhan and Qibla work well without internet access. Its adhan sounds are the clearest thing Deen First lacks beside it.
- The [religion category of F-Droid](https://f-droid.org/en/categories/religion/index.html) has separate apps for Hisn al-Muslim, for the Quran and for prayer times. None of the descriptions read for this audit joins them with an app lock that puts goals first; that is what makes Deen First its own app.

This was a reading of store pages, not a test of those apps.

## Worth doing now, no approval needed

| Idea | Why | Fit |
| --- | --- | --- |
| Correct the four defects of the audit | Trust in counting and reminders comes before anything new | Very high |
| Navigation beside the page on wide and low screens | The bottom bar takes a fifth of a phone in landscape | High |
| Whole names in the bottom bar with very large letters | Older readers are an important group | High |

## Worth doing, but only with the owner's decision

| Idea | Why | What is needed first | Fit |
| --- | --- | --- | --- |
| Morning and evening Adhkar | Already an Amal that can be ticked; the texts are missing | A source with a clear licence, Arabic with references, a Bengali translation, and a review by a scholar. No such data set was found: the ones seen had [no licence for their texts](https://git.tdem.in/khalid-hussain/hisnulMuslimDB) or no Bengali | Very high |
| Small Dua library | Same | Same source and review | High |
| Bengali names of the suras | The Bengali interface shows English names | A checked list of 114 names and its source | High |
| Adhan sound | People expect it from prayer times | A recording whose licence allows it; about 1 to 3 MB each | High |
| Backup protected by a password | The file holds private things: place, record of prayer, chosen apps | Agreement that a forgotten password means a lost backup | Medium |
| Quran recitation | Often asked for | The app must not have internet access. Files would have to be added by the user from the phone; bundling a whole recitation is far too large. Also a licence | Medium |
| Fasting record | Ramadan, make-up days, Mondays and Thursdays | A decision on how rulings that differ are left to the user. A fast can be counted as an Amal today | Medium |
| Month view of the Hijri calendar | Planning Ramadan and the white days | Wording that makes clear it is calculated and that local sighting decides | Medium |
| Daily limit that counts use before midnight | More exact | Small change to a lock rule, which becomes a little stricter | Medium |

## Not recommended

| Idea | Why not |
| --- | --- |
| Islamic learning section | Needs a team of qualified authors and reviewers. Unreviewed lessons would do harm |
| Audio centre | Same, and it needs internet access |
| Comparison with other people, streaks that can be lost | Worship is not a competition; excluded by the product rules |
| Questions and answers by AI | Never: the app gives no rulings |
| Accounts and synchronisation | Against the promise that nothing leaves the phone. Backup covers the change of phone |

## Before publishing

From 30 September 2026, Android installs only apps of verified developers through a list of stores in Brazil, Indonesia, Singapore and Thailand, and [everywhere in 2027](https://developer.android.com/developer-verification/guides). F-Droid is not on that list yet. Installing outside of it then needs an extra step by the user, unless the app is registered. For open-source apps registration is [optional](https://developer.android.com/developer-verification/guides/open-source-app-registration). An account for unlimited distribution costs 25 dollars once and needs proof of identity. Only the owner can decide on this.
