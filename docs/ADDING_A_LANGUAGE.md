# Adding a new app language

Deen First is built so that a new interface language needs **no code changes except one line**. Right-to-left languages (Arabic, Urdu, Persian…) work automatically.

## Steps
1. **Copy** `app/src/main/res/values/strings.xml` to `app/src/main/res/values-<code>/strings.xml`.
   - `<code>` is the language code, e.g. `ur` (Urdu), `id` (Indonesian), `tr` (Turkish), `fr` (French).
2. **Translate** every `<string>` value. Do not translate keys (`name="..."`) or `%1$s` placeholders. Remove lines marked `translatable="false"`.
3. **Add one line** to `app/src/main/java/app/deenfirst/i18n/SupportedLanguages.kt`:
   ```kotlin
   AppLanguage("ur", "اردو", rtl = true),
   ```
   Write the language's own name in its own script.
4. **Check**: `./gradlew testFdroidDebugUnitTest`. The tests fail if any string is missing, if a key is unknown, or if the folder and the list do not match.

The language then appears automatically in **Settings → Language**, and on Android 13+ also in the phone's **Settings → Apps → Deen First → Language**.

## Notes
- **UI language and Quran translation are separate.** Choosing Arabic for the interface does not change which Quran translation is shown.
- The Quran's Arabic text is always shown right-to-left, whatever the interface language.
- Please have a native speaker review a new language before release. Arabic (`values-ar`) is currently a **first draft that needs native review**.
