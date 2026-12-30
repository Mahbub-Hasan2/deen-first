# প্লে স্টোরে প্রকাশ: ধাপে ধাপে

মালিকের জন্য। উপর থেকে নিচে করে যান। Console-এ যা লিখতে হবে, তা ইংরেজিতে কপি করার জন্য দেওয়া আছে। Console-এর মেনুর নাম মাঝে মাঝে বদলায়; Google-এর লেখার সাথে না মিললে Google-এরটাই ঠিক।

## এক নজরে

| কখন | কী করবেন | কোথায় লেখা |
| --- | --- | --- |
| টাকা দেওয়ার আগেই | key বানান, রিলিজ চালান; সাইটে ডাউনলোড চালু হয় | ধাপ ১ থেকে ৩ |
| টাকা দেওয়ার আগেই | দুটি ভিডিও ও ২০ জন পরীক্ষকের ইমেইল জোগাড় করুন | ধাপ ৭ ও ৮ |
| টাকা দেওয়ার দিন | অ্যাকাউন্ট খুলুন, পরিচয় যাচাই করুন | ধাপ ৪ |
| যাচাই হলে | অ্যাপ তৈরি, নিজের key, ফাইল আপলোড, ফর্ম পূরণ | ধাপ ৫ থেকে ৭ |
| তারপর ১৪ দিন | closed test | ধাপ ৮ |
| শেষে | সবার জন্য প্রকাশের আবেদন | ধাপ ৯ |

সাইট, ডাউনলোড ও রিলিজ চলে GitHub আর Vercel-এ। অন্য কোনো অ্যাকাউন্ট বা সাবস্ক্রিপশন বন্ধ হলেও এগুলো চলতে থাকে।

## আগে জেনে নিন: কত দিন লাগবে

- ব্যক্তিগত (Personal) অ্যাকাউন্ট ১৩ নভেম্বর ২০২৩-এর পরে খোলা হলে সবার জন্য প্রকাশের আগে **অন্তত ১২ জন পরীক্ষক নিয়ে টানা ১৪ দিন** closed test চালাতে হয়। আবেদনের দিনও ১২ জনকে যুক্ত থাকতে হবে। [Google-এর নিয়ম](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)
- অ্যাকাউন্টের পরিচয় যাচাই, আর প্রতিটি রিভিউ, আলাদা সময় নেয়।
- তাই নতুন অ্যাকাউন্টে কয়েক দিনে সবার জন্য প্রকাশ সম্ভব নয়; তিন সপ্তাহ বা তার বেশি ধরে রাখুন। ততদিন মানুষ ওয়েবসাইট থেকে নেবে।

## সহজ পথ: ধাপ ১ থেকে ৩ এক কমান্ডে

নিজের কম্পিউটারে, এই repository-র ফোল্ডারে (Windows-এ **Git Bash** খুলে):

```
git checkout main && git pull
bash tools/first-release.sh
```

একটি পাসওয়ার্ড চাইবে, তারপর key বানাবে, GitHub-এ বসাবে ও রিলিজ চালাবে। key থাকবে আপনার হোম ফোল্ডারের `duljah-key`-তে। আগে GitHub CLI দিয়ে একবার `gh auth login` করা থাকলে সব নিজে থেকেই হয়; না থাকলে কী কী হাতে বসাতে হবে তা বলে দেবে। শেষে key-র কপি রাখতে ভুলবেন না।

নিচের ধাপ ১ থেকে ৩ একই কাজ, হাতে করার জন্য।

## ধাপ ১: সাইনিং key (একবারই, নিজের কম্পিউটারে)

এই key-ই প্রমাণ করে অ্যাপটি আপনার। **সাইট আর প্লে স্টোর, দুই জায়গায় একই key লাগবে**; তাহলেই সাইট থেকে নেওয়া মানুষ পরে প্লে স্টোর থেকে হিসাব না হারিয়ে আপডেট পাবে।

Java বা Android Studio থাকা কম্পিউটারে:

```
keytool -genkeypair -v -keystore duljah.jks -alias duljah -keyalg RSA -keysize 4096 -validity 10000
```

- লম্বা একটি পাসওয়ার্ড দিন। নাম-ঠিকানার ঘরে যা লিখবেন, তা APK থেকে সবাই দেখতে পায়; শুধু `Duljah` লিখলেও চলে।
- `keytool` না পেলে Android Studio-র `jbr/bin` ফোল্ডারে আছে।
- `duljah.jks` ও পাসওয়ার্ডের দুটি কপি দুই জায়গায় রাখুন। **হারালে সাইটের অ্যাপে আর কখনো আপডেট দেওয়া যাবে না।**
- key বা পাসওয়ার্ড কখনো চ্যাটে, ইমেইলে বা repository-র ফাইলে দেবেন না।

## ধাপ ২: key-টি GitHub-এর Secret-এ রাখা

key-টিকে লেখায় বদলে ক্লিপবোর্ডে নিন:

```
# Windows (PowerShell)
[Convert]::ToBase64String([IO.File]::ReadAllBytes("$pwd\duljah.jks")) | Set-Clipboard
# macOS
base64 -i duljah.jks | pbcopy
# Linux
base64 -w0 duljah.jks
```

GitHub-এ repository > **Settings > Secrets and variables > Actions > New repository secret**:

| Name | Secret |
| --- | --- |
| `SIGNING_KEY` | উপরের কপি করা লম্বা লেখা |
| `SIGNING_PASSWORD` | key-র পাসওয়ার্ড |

Secret আর পড়ে দেখা যায় না, শুধু বদলানো যায়। এগুলো ব্যবহার হয় শুধু "Release" কাজের সাইন করার ধাপে। তবু GitHub অ্যাকাউন্টে two-factor চালু রাখুন।

## ধাপ ৩: রিলিজ বানানো

GitHub > **Actions > Release > Run workflow**। প্রায় ১৫ মিনিটে:

- পরীক্ষা চলে, অ্যাপ তৈরি ও সাইন হয়।
- GitHub-এ `v0.1.0` রিলিজ প্রকাশ হয়, আর **ওয়েবসাইটের ডাউনলোড বোতাম ১০ মিনিটের মধ্যে নিজে থেকেই চালু হয়**।
- একই রিলিজে প্লে স্টোরের ফাইল `duljah.aab`-ও থাকে। যত পরেই প্লে স্টোরে তুলুন, [এখানেই](https://github.com/Mahbub-Hasan2/duljah/releases/latest) পাবেন।

এরপর নিজের ফোনে সাইট থেকে নামিয়ে দেখুন। পরীক্ষার Duljah আগে থেকে থাকলে অ্যাপ থেকে ব্যাকআপ নিয়ে সেটি মুছে তারপর বসাতে হবে, কারণ তার key আলাদা।

**লাল দাগ এলে** run-টি খুলে লাল লেখাটি পড়ুন:

| লেখা | করণীয় |
| --- | --- |
| `The secret ... is missing` | ধাপ ২-এর Secret-টি বসানো হয়নি, বা নাম ভুল |
| `keystore password was incorrect` | `SIGNING_PASSWORD` ঠিক করে আবার বসান |
| `is published already` | এই সংস্করণ আগেই প্রকাশ হয়েছে; নতুন সংস্করণের জন্য নিচের "পরে প্রতিটি নতুন সংস্করণে" দেখুন |
| অন্য কিছু, যেমন নেটওয়ার্কের ভুল | **Re-run failed jobs** চাপুন |

## ধাপ ৪: Play Console অ্যাকাউন্ট

1. https://play.google.com/console এ অ্যাকাউন্ট খুলুন। একবার ২৫ ডলার লাগে।
2. পরিচয়পত্র দিয়ে যাচাই শেষ করুন। Google আপনার আইনি নাম, দেশ ও যোগাযোগের ইমেইল স্টোরে দেখাতে পারে।
3. **Create app**: নাম `Duljah: Prayer & Dhikr`, ভাষা English (United States), App, **Free**।

## ধাপ ৫: প্রথম আপলোডে নিজের key বেছে নেওয়া (সবচেয়ে জরুরি)

**Test and release > Testing > Closed testing > Create new release**-এ ফাইল দেওয়ার আগে:

1. App signing-এর জায়গায় key বদলানোর বোতাম চাপুন (**Change signing key / Use a different key**)।
2. **Export and upload a key from Java keystore** বাছুন, `pepk.jar` নামান, আর `encryption_public_key.pem` ফাইলটিও। তারপর যে ফোল্ডারে এগুলো আছে সেখানে চালান (Console-এ অন্য কমান্ড দেখালে সেটাই চালাবেন):

   ```
   java -jar pepk.jar --keystore=duljah.jks --alias=duljah --output=output.zip --include-cert --rsa-aes-encryption --encryption-key-path=encryption_public_key.pem
   ```
3. তৈরি হওয়া `output.zip` আপলোড করুন।

এটি না করলে Google নিজের একটি key বানিয়ে নেবে। তখন সাইট থেকে নেওয়া সবাইকে অ্যাপ মুছে আবার বসাতে হবে। প্রথম রিলিজ চালু হওয়ার আগেই ঠিক করতে হয়।

তারপর `duljah.aab` আপলোড করুন। Release notes: `fastlane/metadata/android/<ভাষা>/changelogs/1.txt`।

## ধাপ ৬: স্টোরের পাতা

**Grow > Store presence > Main store listing**। সব তৈরি আছে `fastlane/metadata/android/` ফোল্ডারে; বাংলা `bn-BD`, আরবি `ar`, ইংরেজি `en-US`।

| ঘর | ফাইল |
| --- | --- |
| App name | `title.txt` |
| Short description | `short_description.txt` |
| Full description | `full_description.txt` |
| App icon, 512×512 | `images/icon.png` |
| Feature graphic, 1024×500 | `images/featureGraphic.png` |
| Phone screenshots, ৮টি | `images/phoneScreenshots/` |

- Category: **Lifestyle**
- Website: `https://duljah.vercel.app`
- Email: আপনার যোগাযোগের ঠিকানা

## ধাপ ৭: App content-এর প্রশ্ন

| প্রশ্ন | উত্তর |
| --- | --- |
| Privacy policy | `https://duljah.vercel.app/privacy` |
| Ads | No |
| App access | All functionality is available without special access |
| Content rating | Reference/utility ধরনের অ্যাপ; সহিংসতা, যৌনতা, জুয়া, ব্যবহারকারীদের কথা বলা, কেনাকাটা: সব No |
| Target audience | 13-15, 16-17, 18+। ১৩-র নিচে বাছবেন না, তাহলে শিশুদের অ্যাপের আলাদা নিয়ম লাগে |
| News, Government, Financial, Health | No |
| Advertising ID | No |

### Data safety

Google-এর ভাষায় ফোন থেকে কোনো তথ্য বাইরে গেলেই তা "collected"। অ্যাপ নিজে কিছু জমা করে না, কিন্তু ছুটির ক্যালেন্ডার আনার সময় **কোন দেশের** ক্যালেন্ডার, তা Google দেখতে পায়। গোপনীয়তা নীতিতেও তা লেখা আছে। দুই জায়গার কথা যেন না মেলার অভিযোগ না ওঠে, তাই সাবধানী উত্তর:

| প্রশ্ন | উত্তর |
| --- | --- |
| Does your app collect or share any of the required user data types? | Yes |
| Data type | Location > **Approximate location** (শুধু দেশ) |
| Collected / Shared | Collected ও Shared (Google-এর ক্যালেন্ডার) |
| Processed ephemerally | No (Google কতক্ষণ রাখে তা আমরা জানি না) |
| Required or optional | Users can choose (সেটিংসে বন্ধ করা যায়) |
| Purpose | App functionality |
| Is all data encrypted in transit? | Yes (HTTPS) |
| Account creation | My app does not allow users to create an account |

আর কিছু বাছবেন না: নামাজ, কুরআন, আমল ও অ্যাপ লকের তথ্য ফোনেই থাকে।

### অনুমতির ব্যাখ্যা

Console যেগুলো চাইবে, শুধু সেগুলোর ঘরে বসান।

Foreground service, **special use** (app lock):

```
The user chooses apps that should wait until the user's own daily goals (Quran, Amal) are done. While this app lock is turned on by the user, the service notices which app is opened and shows the user's goals before a chosen app. It runs only while the user has the lock turned on, and a notification is always visible. If the service is interrupted, chosen apps open without the pause the user asked for. No other foreground service type describes this use. Nothing about used apps is stored or sent.
```

Foreground service, **media playback** (adhan):

```
Plays the adhan at prayer times when the user has turned it on. A notification with a stop button is visible while it plays. If the service is interrupted, the adhan stops in the middle or is not heard.
```

**Exact alarms** (`SCHEDULE_EXACT_ALARM`):

```
Prayer times are tied to an exact minute. The user turns on reminders or the adhan for prayer times and expects them at that minute. The permission is given by the user in the system settings; without it the app uses inexact alarms.
```

**Usage access** (`PACKAGE_USAGE_STATS`):

```
Core feature of the optional app lock: it shows which app is in front, so that the user's goals appear before the apps the user chose, and how long such an app was open today if the user set a daily limit. The user gives this access in the system settings after an explanation in the app. The data is read on the device only, and is never stored or sent.
```

**Display over other apps** (`SYSTEM_ALERT_WINDOW`):

```
Shows the user's own daily goals when an app the user chose for the app lock is opened. Phone, SMS, Settings and emergency calls are never covered.
```

### ভিডিও

Foreground service-এর প্রতিটি ধরনের জন্য ভিডিওর লিংক চাইবে। ফোনের screen recorder দিয়ে করুন, YouTube-এ **Unlisted** হিসেবে দিন। প্রতিটি ৩০ থেকে ৬০ সেকেন্ড।

1. **App lock:** দ্বীন ফোকাস খুলুন > একটি অ্যাপ বাছুন > চালু করুন > উপরের নোটিফিকেশন দেখান > হোমে গিয়ে সেই অ্যাপ খুলুন > দরজার স্ক্রিন দেখান > অ্যাপ লক বন্ধ করুন, নোটিফিকেশন চলে যাওয়া দেখান।
2. **Adhan:** সেটিংসে আজান চালু করুন > নামাজের সময়ে আজান বাজা ও নোটিফিকেশন দেখান > থামানোর বোতাম চাপুন।

## ধাপ ৮: ১২ জনের পরীক্ষা

1. একটি Google Group খুলুন, যেমন `duljah-testers`। Closed testing > **Testers**-এ তার ঠিকানা দিন।
2. দেশ বাছুন: Bangladesh, Qatar এবং পরীক্ষকেরা যেখানে আছেন।
3. রিলিজটি রিভিউতে পাঠান। অনুমোদনের পর **opt-in link** পাবেন।
4. ১২ জনের বদলে ২০ জনকে নিন, কেউ মাঝপথে চলে গেলেও যেন ১২-র নিচে না নামে।

পাঠানোর লেখা:

```
আসসালামু আলাইকুম। আমার ফ্রি ইসলামিক অ্যাপ দুলজাহ প্লে স্টোরে আনতে ১৪ দিনের একটি পরীক্ষা লাগবে। একটু সাহায্য করবেন?
১. এই গ্রুপে যোগ দিন: [Google Group-এর লিংক]
২. এই লিংকে "Become a tester" চাপুন, তারপর প্লে স্টোর থেকে অ্যাপটি নিন: [opt-in link]
৩. ১৪ দিন অ্যাপটি রাখুন ও ব্যবহার করুন। ভুল বা কঠিন কিছু পেলে আমাকে জানান।
```

পরীক্ষকেরা যা জানান, লিখে রাখুন। আবেদনে Google জিজ্ঞেস করে: পরীক্ষক কীভাবে পেলেন, তারা কী কী ব্যবহার করলেন, কী মতামত দিলেন, আর আপনি কী বদলালেন। সত্যি উত্তর দিন।

## ধাপ ৯: সবার জন্য প্রকাশ

১৪ দিন পরে **Dashboard > Apply for production**। অনুমোদন পেলে Production-এ একই রিলিজ তুলুন ও দেশ বাছুন।

ওয়েবসাইট ঘণ্টায় একবার দেখে অ্যাপটি প্লে স্টোরে এসেছে কি না। এলে প্লে স্টোরের বোতাম নিজে থেকেই বসে যায়।

## পরে প্রতিটি নতুন সংস্করণে

1. `app/build.gradle.kts`: `versionCode` এক বাড়ান, `versionName` বদলান।
2. তিন ভাষায় `changelogs/<versionCode>.txt` লিখুন, main-এ merge করুন।
3. Actions > Release চালান, তারপর নতুন `duljah.aab` Play Console-এ তুলুন।

সাইট থেকে নেওয়া অ্যাপ নিজে থেকে আপডেট হয় না; মানুষকে সাইটে এসে নতুনটি নিতে হয়।

## সাইট থেকে দেওয়া নিয়ে একটি নিয়ম

Google এখন প্লে স্টোরের বাইরের অ্যাপেও [ডেভেলপারের পরিচয় যাচাই](https://developer.android.com/developer-verification/guides) আনছে। ৩০ সেপ্টেম্বর ২০২৬ থেকে ব্রাজিল, ইন্দোনেশিয়া, সিঙ্গাপুর ও থাইল্যান্ডে চালু, ২০২৭-এ সারা বিশ্বে। Play Console অ্যাকাউন্ট যাচাই হলে সেখানেই `com.duljah.app` ও আপনার key নিবন্ধন করে নিন।
