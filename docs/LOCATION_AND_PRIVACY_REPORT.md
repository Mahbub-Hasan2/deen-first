# Location and privacy

| Question | Answer |
|---|---|
| How is the place set? | By searching a city, by typing coordinates, or by one reading from the phone |
| Which permission? | `ACCESS_COARSE_LOCATION`, asked only when the user taps the button or turns on "Follow my place" |
| Why not the precise one? | Android's approximate place is good to [about 3 km²](https://developer.android.com/training/location/permissions). That changes a prayer time by a few seconds |
| What if it is refused? | City search and coordinates work without it |
| Is there a default city? | No. Without a place there are no times |
| Is the user followed? | Only if "Follow my place" is on: when the app is opened, at most once an hour, never in the background. The place changes after 10 km or in another time zone |
| What is kept? | Coordinates to two decimals (about 1 km), name, country and time zone, on the phone |
| Does it leave the phone? | No. The app reads two public files from the internet. Google can see for which country a holiday calendar was asked for, and nothing more exact. The place is in a backup file, which the user makes and keeps |
| Time zone | That of the place, not of the phone; both are compared and a difference is told |

New in this step: the chosen Hijri method, the first days of months, minutes of care, the rule for short nights and the Ramadan reminders. They are settings on the phone and part of the backup. A version of the app from before this step refuses a backup made with them. No new permission.

Not tested: a real reading of the place on a phone.
