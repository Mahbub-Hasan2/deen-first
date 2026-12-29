<img src="docs/brand/icon.svg" width="96" height="96" alt="">

# Deen First

**Your Deen before your screen — আপনার স্ক্রিনের আগে আপনার দ্বীন**

Deen First is a completely free, open-source Android app that helps Muslims read the Quran consistently, keep up daily Amal and Dhikr, and use their phone with intention. Before selected distracting apps open, the day's own chosen goals come first.

- **Free forever.** No ads, subscriptions, premium features or in-app purchases.
- **Private.** No account, no tracking, no analytics. Your data stays on your phone. The internet is used only to read two public files, the project's own corrections and Google's holiday calendar of your country, and you can turn that off.
- **Offline-first.** Everything works without internet; with it, dates and times are kept up to date.
- **Honest.** The app never claims you have read or prayed; it trusts you.
- **Multilingual.** English, বাংলা and العربية (right-to-left) from the start, and built so more languages can be added easily (see [docs/ADDING_A_LANGUAGE.md](docs/ADDING_A_LANGUAGE.md)).

> Status: version 0.1.0 is ready for testing. Not yet released.

## বাংলায় সংক্ষেপে
Deen First একটি সম্পূর্ণ ফ্রি, ওপেন সোর্স Android অ্যাপ। এটি নিয়মিত কুরআন পড়া, দৈনিক আমল ও যিকির, আর ফোনের সচেতন ব্যবহারে সাহায্য করে। বিজ্ঞাপন, অ্যাকাউন্ট বা ট্র্যাকিং নেই। আপনার সব ডেটা আপনার ফোনেই থাকে।

অ্যাপের সবকিছু ইন্টারনেট ছাড়াই চলে। ইন্টারনেট লাগে শুধু তারিখ ও নামাজের সময় ঠিক রাখতে, দুটি উন্মুক্ত ফাইল পড়ার জন্য: এই প্রকল্পের নিজের সংশোধনের ফাইল, আর আপনার দেশের জন্য গুগলের ছুটির ক্যালেন্ডার। চাইলে এটি বন্ধ করা যায়। বিস্তারিত আছে [গোপনীয়তা নীতিতে](PRIVACY.md#বাংলায়)।

## Building
Requirements: Android Studio (or JDK 17+) and the Android SDK.

```
./gradlew assembleFdroidDebug      # build
./gradlew testFdroidDebugUnitTest  # guardrail tests (privacy, translations)
```

Build flavors: `fdroid` (full features) and `play` (Google Play build, without the accessibility-based reliable mode of the app lock).

To publish a version, see [docs/RELEASING.md](docs/RELEASING.md).

## Licences
- Code: **GPL-3.0-or-later** — see [LICENSE](LICENSE).
- Name and logo: see [TRADEMARK.md](TRADEMARK.md). Forks must use a different name and icon.
- Logo and artwork: CC BY-NC-SA 4.0.
- Quran text, translations and fonts keep their own terms: see [CONTENT_LICENSES.md](CONTENT_LICENSES.md).

## Contributing
Contributions are welcome, especially translations. Please read [CONTRIBUTING.md](CONTRIBUTING.md). Every commit must be signed off (DCO).

## Contact
Created by **Munir Uddin Mahbub** — mahbubdev1@gmail.com — https://mahbubdev1.vercel.app/
