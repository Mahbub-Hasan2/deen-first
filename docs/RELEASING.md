# Releasing Duljah

## Before every release
1. `./gradlew testFdroidDebugUnitTest testPlayDebugUnitTest lintFdroidDebug lintPlayDebug` passes, and so does the CI.
2. Raise `versionCode` by one and set `versionName` in `app/build.gradle.kts`.
3. Write `fastlane/metadata/android/<language>/changelogs/<versionCode>.txt` (at most 500 characters).
4. Try the release build on a real phone: the app lock with the screen off for an hour, a reminder, a restart of the phone, the widget, a backup and its restore, TalkBack.
5. Merge to `main`, then start Actions > Release. It tests, builds, signs, and publishes `duljah.apk` as the GitHub release `v<versionName>`; F-Droid builds from that tag. The website reads `release.json` of the newest release and offers the file by itself. The bundle for Play, `duljah.aab`, is kept with the release.

## Where 0.1.0 stands
Done: the release and the bundle for Play are built and checked, the texts and pictures of the stores are up to date in three languages, `versionCode` is 1. The workflow "Release" signs and publishes.

Still to do, by the owner: run `bash tools/first-release.sh`, which makes the signing key, puts it into the two secrets and starts the workflow, then follow [PLAY_STORE.bn.md](PLAY_STORE.bn.md) (in Bengali). A build signed for testing has another key: the published app cannot be installed over it. Make a backup in the app first, remove the test version, install the published one and restore.

## Still open before 1.0
- A scholar's review of the duas and adhkar; the app says that it is open.
- An adhan with the words of Fajr whose owner allows its use. The code stands in the commit "Give Fajr an adhan of its own".
- The Arabic interface needs a review by a native speaker.
- The 19 district towns with approximate coordinates (see `content/README.md`) need checking.
- `applicationId` can never change after the first release.

## Signing key
Make it once, on your own computer, and keep two copies in different places. Whoever has it can publish updates; without it, nobody can.

```
keytool -genkeypair -v -keystore duljah.jks -alias duljah -keyalg RSA -keysize 4096 -validity 10000
```

The website and Google Play must use this one key, so that people who took the app from the website get their updates from Play later. The website offers the `play` build for the same reason.

For the workflow, the key lies in two secrets of the repository: `SIGNING_KEY`, the file in base64, and `SIGNING_PASSWORD`. Only the signing step reads them, in a job where no other code of the project runs (`tools/sign.sh`).

Never put the key or its password into a file of this repository, an issue or a chat. `.gitignore` already leaves out `*.jks` and `*.keystore`.

## F-Droid
- F-Droid builds the `fdroid` flavor itself from the tag and reads the texts and pictures in `fastlane/metadata/android/`.
- Open a merge request at https://gitlab.com/fdroid/fdroiddata with a file `metadata/com.duljah.app.yml`: licence `GPL-3.0-or-later`, this repository, `gradle: [fdroid]`, and the tag as commit.
- Name the anti-feature `NonFreeAssets`: the translations may only be used non-commercially, and the artwork is CC BY-NC-SA.

## Google Play
Everything is in [PLAY_STORE.bn.md](PLAY_STORE.bn.md): the order of the steps, the answers for the console, and the texts for the permissions. The three things that cannot be repaired later:
- Choose our own signing key at the first upload, not one made by Google.
- `applicationId` can never change.
- A new personal account needs a closed test with 12 testers for 14 days before the app can be published for everybody.

The `play` build has no accessibility service, so no declaration is needed for it.

## The pictures
The screenshots are drawn from the app's own screens with made-up example data. Replace them when the screens change.
