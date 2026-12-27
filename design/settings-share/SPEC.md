# Settings: adhan with one touch, the website, and sharing the app

Asked for by the founder on 27 December 2026. It adds to `design/settings-v3/SPEC.md`; everything there stays, except that the page now scrolls (01 and 02) and the two fields at its end become three. Pictures are 360 x 800 dp, the HTML beside each is the exact source. While scrolling, back and title stay in the head as they do now, unlike 02 and 05.

## 1. Adhan

- **Last line of the first card:** speaker icon, "Adhan" / "আজান", switch. It shows and changes what exists already (`adhanOn`, `prayersOn`, the chosen recording); no new setting. It is on only if all that is needed is there: same condition as `adhan_is_on` on the page of the reminders, and the permission for notifications.
- **On:** the same change as the switch of `AdhanScreen` (it also turns the prayer reminders on), from one common function for both. Before that, whatever is missing is asked for, one after the other, in the way the app does it now: first the place for the prayer times, then notifications, then exact alarms. If the user refuses the place or notifications, the switch stays off and one line says why, with a way to repair it. Without exact alarms it is on, and the sheet says what the app says now (`adhan_exact`).
- Then the sheet 03, only when it was turned on here: title "The adhan is on", which adhan it is with a button to hear it (the player of `AdhanScreen`; it stops when the sheet closes), **that at Fajr only a notification comes** as long as no recording for Fajr is chosen, because the app's adhan does not have the words of Fajr (rule of `AdhanLibrary`, unchanged), and when it stays silent (`adhan_respects`, short; the whole text stays on its page). "More options" opens the page Adhan. With a recording for Fajr that line gives its name.
- **Off:** at once, without a question. Only the adhan goes off, the prayer reminders stay as they are.
- A touch on the word opens the page Adhan, only the switch switches, as with "Fetch holiday news". TalkBack: two elements.
- The entry on the page of the reminders stays.

## 2. Website

- Field "Website" / "ওয়েবসাইট" at the end, and a line on the page About. Opens `https://deen-first.vercel.app/` in the browser, in Bengali `https://deen-first.vercel.app/bn`. For a missing browser the existing words.
- One constant for the address, in `AppInfo`. `WEBSITE_URL` there is the page of the creator: rename it so that they cannot be mixed up; it stays in About under his name.
- The app itself connects to nothing new: the browser opens the page. `ManifestPrivacyTest` stays as strict as it is.

## 3. Sharing

- Field "Tell your friends" / "বন্ধুদের জানান", "Free, no ads", button "Share". It opens the sheet 04. Also a line on the page About.
- **With picture:** the phone's own share window (`ACTION_SEND`, `image/jpeg`, with the text in `EXTRA_TEXT`), so WhatsApp, Facebook and all others are there without naming or asking for any app. The picture is in `pictures/`: `share-bn.jpg` for Bengali, `share.jpg` for the others. Put into the app unchanged and passed on by a `FileProvider` of androidx.core (already used) that can give out only this one folder of the cache; not exported, permission only for reading. No permission for storage.
- **Only the link:** the same window with `text/plain`. **Copy:** puts the text with the link on the clipboard; below Android 13 the app says "Copied", from 13 on the phone does.
- **More pictures and texts:** opens `/share`, in Bengali `/bn/share`, in the browser.
- Text, in the language of the app, address in a line of its own at the end:
  - bn: `আগে কুরআন, তারপর বাকি সব। Deen First, বিজ্ঞাপন ছাড়া ফ্রি ইসলামিক অ্যাপ। অ্যাকাউন্ট লাগে না।`
  - en: `Quran first, then everything else. Deen First, a free Islamic app without ads. No account needed.`
  - ar: to be written, and named to the founder for checking.
- Nothing about the user is in it: no name, no counts, no address with a mark to follow it. The app does not count shares.
- **It never asks by itself:** no window, no reminder, no dot, no reward.

## 4. Look

- The field for sharing: ground `#DDEEE4`, dark `#1D3A2C`, the app's sign (`AppMark`) on `#0A3B2C`. Below it three fields of 78 dp, icon above the word, at most two lines: Backup and data, Website, About the app. With letters larger than 1.3 all four become lines of a card.

## 5. Check

- Tests: switch and `AdhanScreen` always show the same; turning on without place, without notifications, without exact alarms; turning off keeps the reminders; the Fajr line with and without a recording; address and text for each language; the share intents have picture, type, text and only reading permission; the provider gives out nothing else.
- Dark theme, English, Arabic, letters at 200 %, landscape.

Not drawn: English, Arabic, large letters, the case that something is missing.
