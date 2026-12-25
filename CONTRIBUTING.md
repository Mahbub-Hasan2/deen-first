# Contributing to Deen First

JazakAllahu khairan for wanting to help. Contributions of every kind are welcome: translations, bug reports, design, code and content review.

## Ground rules (never broken)
1. **Free forever**: no ads, payments, subscriptions or paid features.
2. **Privacy**: the internet is used only to read the project's own file of corrections and Google's public holiday calendar of the user's country (`data/UpdateSource.kt`); nothing else about the user can be seen; no analytics, tracking, Firebase, Google Play Services or third-party SDKs that send data.
3. **Quran text and translations are never modified.** They are imported verbatim from their sources (see CONTENT_LICENSES.md).
4. **No AI-generated religious content.** Duas, Adhkar and rulings come only from referenced, reviewed sources.
5. **No guilt or shame** in wording, and no public comparison or leaderboards.
6. The app never relaxes a user's rules automatically.

## Developer Certificate of Origin (DCO)
Every commit must be signed off, which certifies that you wrote the change or have the right to submit it under GPL-3.0-or-later ([developercertificate.org](https://developercertificate.org/)):

```
git commit -s -m "Your message"
```

This adds `Signed-off-by: Your Name <you@example.com>`. You keep the copyright of your contribution. Because ownership is shared, no single person can later make Deen First closed or paid.

## Translations
See [docs/ADDING_A_LANGUAGE.md](docs/ADDING_A_LANGUAGE.md). Please translate meaning naturally; keep it gentle and respectful.

## Religious content
Changes to Duas, Adhkar or ruling labels need a source (book + number) and review before merging.

## Code
- Kotlin + Jetpack Compose. Every user-visible text goes in `strings.xml`, never hard-coded.
- Use `start`/`end`, never `left`/`right`, so right-to-left languages work.
- Run `./gradlew testFdroidDebugUnitTest` before opening a pull request.
- Every source file starts with `// SPDX-License-Identifier: GPL-3.0-or-later`.
