# Online and offline

## As it is

The app works offline only. It does not ask for the `INTERNET` permission, and `CLAUDE.md`, the privacy text and three tests hold it to that.

| Data | Where it comes from | Shown as |
|---|---|---|
| Prayer times | Calculated on the phone | "Calculated on this phone, without internet" |
| Hijri dates | Calculated on the phone, first day of a month set by the user if wanted | "Calculated" or "Set by you" |
| Quran, translations, cities, sura names | In the app, with checksums | In "Sources" |

There is nothing to synchronise, so there is no "last updated".

## Why synchronisation was not built

1. **It breaks a rule of the project** that is promised to users: no internet permission. Only the owner can change that.
2. **No source was confirmed.** The official pages of Qatar (islam.gov.qa, qatarch.com, data.gov.qa), Bangladesh (islamicfoundation.gov.bd), Malaysia (e-solat.gov.my) and Singapore (data.gov.sg) could not be opened from where this was built. A web search found no public interface of the Ministry of Awqaf in Qatar. The one clear hit was Singapore, where MUIS [publishes its timetable as open data](https://data.gov.sg/collections/2312/view). General services such as Aladhan calculate too; they are not official.
3. **It would gain little.** For Doha the calculation already equals the published table except for 1 minute at Asr.

## If the owner decides for it

It should be a separate step with these limits:

- Off until the user turns it on, with a clear explanation. The privacy text, the store texts and the tests change first.
- One plain download per country and year of a file, over HTTPS. The place is never sent; the phone picks its own rows.
- Only sources with a named authority and written terms.
- A file is checked before it is kept: complete year, times in order, each within a few minutes of the calculation. If it fails, the old one stays.
- Without a valid file, or for another place, the calculation is used and says so. The user's own minutes stay visible on top.
- States to show: official timetable of *authority* with date, or calculated.
