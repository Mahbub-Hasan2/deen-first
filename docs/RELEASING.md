# Releasing Deen First

## Before every release
1. `./gradlew testFdroidDebugUnitTest testPlayDebugUnitTest lintFdroidDebug lintPlayDebug` passes, and so does the CI.
2. Raise `versionCode` by one and set `versionName` in `app/build.gradle.kts`.
3. Write `fastlane/metadata/android/<language>/changelogs/<versionCode>.txt` (at most 500 characters).
4. Try the release build on a real phone: the app lock with the screen off for an hour, a reminder, a restart of the phone, the widget, a backup and its restore, TalkBack.
5. Commit, then tag that commit: `git tag -s v0.1.0`. F-Droid builds from the tag.

## Where 0.1.0 stands
Done: both release builds and the bundle for Play are built and checked, the texts and pictures of the stores are up to date in three languages, `versionCode` is 1.

Still to do, by the owner:
- Try the release build on a real phone (step 4 above).
- Make the signing key (below). A build signed for testing has another key: the published app cannot be installed over it. Make a backup in the app first, remove the test version, install the published one and restore.
- Tag the commit and send it to the stores.

## Still open before 1.0
- A scholar's review of the duas and adhkar; the app says that it is open.
- An adhan with the words of Fajr whose owner allows its use. The code stands in the commit "Give Fajr an adhan of its own".
- The Arabic interface needs a review by a native speaker.
- The 19 district towns with approximate coordinates (see `content/README.md`) need checking.
- `applicationId` can never change after the first release.

## Signing key
Make it once, on your own computer, and keep two copies in different places. Whoever has it can publish updates; without it, nobody can.

```
keytool -genkeypair -v -keystore deenfirst.jks -alias deenfirst -keyalg RSA -keysize 4096 -validity 10000
```

Never put the key or its password into this repository, an issue or a chat. `.gitignore` already leaves out `*.jks` and `*.keystore`.

## F-Droid
- F-Droid builds the `fdroid` flavor itself from the tag and reads the texts and pictures in `fastlane/metadata/android/`.
- Open a merge request at https://gitlab.com/fdroid/fdroiddata with a file `metadata/app.deenfirst.yml`: licence `GPL-3.0-or-later`, this repository, `gradle: [fdroid]`, and the tag as commit.
- Name the anti-feature `NonFreeAssets`: the translations may only be used non-commercially, and the artwork is CC BY-NC-SA.

## Google Play
- Build `./gradlew bundlePlayRelease`, sign the bundle with the key above, and turn on Play App Signing.
- The texts and pictures are the same as for F-Droid. The privacy policy is `PRIVACY.md`; Play asks for a public link to it.
- Data safety: no data is collected and none is shared.
- Play asks why these are needed. Answers:
  - Foreground service, special use: the app lock notices which app is opened, only while the user has turned the lock on.
  - Usage access: which app is in front, and for how long if the user sets a daily limit. Nothing is stored or sent.
  - Display over other apps: shows the Deen First screen when an app the user chose is opened.
  - Exact alarms: prayer times and reminders the user sets.
- The `play` build has no accessibility service, so no declaration is needed for it.
- Check the current rules for new developer accounts: Play may ask for a closed test with a number of testers first.

## The pictures
The screenshots are drawn from the app's own screens with made-up example data. Replace them when the screens change.
