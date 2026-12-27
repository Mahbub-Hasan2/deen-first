# Settings: adhan with one touch, the website, and sharing the app

Asked for by the founder on 27 December 2026. It adds to `design/settings-v3/SPEC.md`; everything there stays, except that the page now scrolls (01 and 02) and the two fields at its end become three. Pictures are 360 x 800 dp, the HTML beside each is the exact source. While scrolling, back and title stay in the head as they do now, unlike 02 and 05.

## 1. Adhan

- **Last line of the first card:** speaker icon, "Adhan" / "আজান", switch. It shows and changes what exists already (`adhanOn`, `prayersOn`, the chosen recording); no new setting. It is on only if all that is needed is there: same condition as `adhan_is_on` on the page of the reminders, and the permission for notifications.
- **On:** the same change as the switch of `AdhanScreen` (it also turns the prayer reminders on), from one common function for both. Before that, whatever is missing is asked for, one after the other, in the way the app does it now: first the place for the prayer times, then notifications, then exact alarms. If the user refuses the place or notifications, the switch stays off and one line says why, with a way to repair it. Without exact alarms it is on, and the sheet says what the app says now (`adhan_exact`).
- Then the sheet 03, only when it was turned on here: title "The adhan is on", the adhan of the app and that of Fajr, each with its name and a button to hear it (the player of `AdhanScreen`; one at a time, it stops when the sheet closes), and the switch for Fajr of section 1b (the whole text about silence stays on its page). If the user chose other recordings, their names stand here. "More options" opens the page Adhan.
- **Off:** at once, without a question. Only the adhan goes off, the prayer reminders stay as they are.
- A touch on the word opens the page Adhan, only the switch switches, as with "Fetch holiday news". TalkBack: two elements.
- The entry on the page of the reminders stays.

## 1b. The adhan of Fajr sounds too

Founder's decision, 27 December 2026: Fajr gets an adhan of its own, with the words "as-salatu khayrun min an-nawm". Until now only a notification came.

**The recording:** [Eid al-Fitr Fajr azan at Malmö Mosque - 19 August 2012.webm](https://commons.wikimedia.org/wiki/File:Eid_al-Fitr_Fajr_azan_at_Malm%C3%B6_Mosque_-_19_August_2012.webm), Wikimedia Commons, 4 min 8 s, called by Besim Azemi, author Islamic Center Malmö, CC BY 3.0, licence reviewed on Commons on 12 February 2020. The mosque published it itself. Nobody has listened to it for this app yet.

1. Take it only from Wikimedia Commons (`upload.wikimedia.org`), and compare its SHA-1 with the one the Commons API gives. Read the licence on the page again before using it. No copy from another app or repository, no other recording instead: many "free" ones on the internet are by known reciters without any proof of permission.
2. Take out the sound only. Allowed: cutting silence or other sound before the first and after the last word, mono, MP3 at about 96 kbit/s, and one even change of loudness to match the app's adhan (integrated loudness, no clipping). Not allowed: cutting or moving anything within the adhan, effects, noise removal that changes the voice.
3. **Check that it is complete and right:** all lines in the right order and number, the words of Fajr twice after "hayya 'ala-l-falah", nothing else before or after (it was called on the morning of Eid). Say honestly how this was checked. **The founder listens to the whole file before the pull request is merged**; give him the file.
4. If it cannot be downloaded, is not complete or sounds bad: leave Fajr as it is now, finish all the rest and tell the founder. Do not take something else.
5. CC BY 3.0 asks for it: name, author, link to the source and the licence, and what was changed, in `CONTENT_LICENSES.md`, `docs/CONTENT_SOURCE_AND_LICENSES.md` and in the app where the source of the first adhan stands (`AppInfo`, page Adhan). Checksum in `ContentChecksums`, as for the other one.

**In the app:** the list of recordings has it as "Adhan of Fajr" / "ফজরের আজান", and it can be chosen only for Fajr, never for other prayers. Without a choice of the user, Fajr uses it. Who chose a recording for Fajr keeps it. Who uses an own recording for all prayers ("the same") keeps that at Fajr too, and can choose the new one. "Only the notification" can still be chosen for Fajr. `adhan_fajr_note` goes. Backup and restore know the new choices; an older backup still works.

### "Sound at Fajr even when silent" / "ফজরে সাইলেন্টেও বাজান"

Founder's decision, 27 December 2026. One new switch, **off until the user turns it on**, in the sheet 03 and on the page Adhan below the recording of Fajr. The switch for the adhan never turns it on.

| At the time of Fajr | Switch off (as now) | Switch on |
| --- | --- | --- |
| Phone silent or on vibrate | notification | sounds |
| The user's quiet time in the app | notification | sounds |
| Do Not Disturb that lets alarms through | notification | sounds |
| Do Not Disturb without alarms, "total silence" | notification | notification: the app does not go around it and asks for no access to it |
| In a call, more than 3 minutes late, no exact alarm | notification | notification |

- Only for Fajr. For the other four prayers nothing changes, whatever the phone is set to.
- The adhan already uses the alarm sound (`USAGE_ALARM`), so no new permission is needed and the phone's own sound settings are never changed. If the alarm volume of the phone is 0, the page says so; it is not raised by the app.
- It must be easy to stop: the button in the notification as now, also on the locked screen, and a volume key while it plays if that is possible without a new permission; otherwise tell the founder.
- Below the switch: off "At other prayers it stays silent when the phone is silent" / "অন্য নামাজে সাইলেন্ট থাকলে বাজবে না"; on the page Adhan also "It uses the alarm volume of your phone" / "ফোনের অ্যালার্মের ভলিউমে বাজবে". `adhan_respects` gets the exception for Fajr.
- If the switch is off and the user's quiet time covers the next Fajr, the page Adhan says so.
- The rule stands in `AdhanMoment`, as a tested function, not in the scheduler. The switch is kept with the other settings of the reminders and in the backup; an older backup means off.

**Tests:** Fajr without a choice, with an own one, with "only the notification", after an update from the old version, from an old backup; it is never offered for other prayers; checksum; the hint when the quiet time covers Fajr; every line of the table above for Fajr and for another prayer, switch on and off; off after an update and from an old backup.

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

- Tests: switch and `AdhanScreen` always show the same; turning on without place, without notifications, without exact alarms; turning off keeps the reminders; section 1b; address and text for each language; the share intents have picture, type, text and only reading permission; the provider gives out nothing else.
- Dark theme, English, Arabic, letters at 200 %, landscape.

Not drawn: English, Arabic, large letters, the case that something is missing.
