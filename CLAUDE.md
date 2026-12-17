# Deen First — rules for AI coding agents (Claude Code, Codex)

Read this before changing anything. AGENTS.md points here.

## Product rules (never break)
- Free forever: never add ads, billing, subscriptions, paid features, donation prompts in the app.
- **Never add `android.permission.INTERNET`** or any networking library. `ManifestPrivacyTest` enforces this.
- Never add Firebase, Google Play Services, analytics, crash reporting or ad SDKs.
- Never modify Quran text or translations; never generate religious content (Duas, Adhkar, rulings) with AI.
- Never make the app relax a user's lock rules automatically, and never suggest it (decision C23).
- Gate wording is "Deen First (order)": Quran/Amal are never framed as earning minutes (C9).
- Phone, SMS, Settings, launcher and emergency calls must never be blockable (C10).
- No guilt or shame in wording; no streak-loss language; no public comparison.

## Code rules
- Kotlin, Jetpack Compose, Material 3, Room, DataStore, WorkManager. Manual DI (`DeenFirstApp`).
- Every user-visible string in `res/values/strings.xml` **and** every `values-xx` (bn, ar…). `StringParityTest` enforces parity.
- Use start/end, never left/right (RTL support). Arabic UI is a near-term goal.
- New languages: only `values-xx/strings.xml` + one line in `i18n/SupportedLanguages.kt`.
- SPDX header `// SPDX-License-Identifier: GPL-3.0-or-later` on every source file.
- Dependencies must be GPL-3.0-compatible (Apache-2.0, MIT, BSD, LGPL) and versioned in `gradle/libs.versions.toml`.
- Small, focused changes; add/keep unit tests for logic (Khatm, gate targets, emergency unlock, day reset).

## Commands
```
./gradlew assembleFdroidDebug
./gradlew testFdroidDebugUnitTest
```
On the founder's PC: JAVA_HOME=D:\Android\AndroidStudio\jbr, SDK D:\Android\Sdk, GRADLE_USER_HOME=D:\Android\.gradle.

## Source of truth
Product decisions: `../DECISIONS.md` and `../PRD_BN.md` (planning folder, Bengali). If code and PRD disagree, ask the founder.
