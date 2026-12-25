# Every screen

Picture: `screens/<File>.jpg` (780 px wide = 390 dp at 2x). Exact values: `reference/<File>.html` (inline styles, 1 px = 1 dp, font px = sp).
Code paths are below `app/src/main/java/app/deenfirst/`.

| File | Screen | Code |
| --- | --- | --- |
| 01-Today | আজ, বিকালে | ui/today/TodayScreen.kt, Sky.kt |
| 02-TodayFajr | আজ, ফজরের সময় | ui/today |
| 03-TodayDhuhr | আজ, দুপুরে | ui/today |
| 04-TodayMaghrib | আজ, মাগরিবের সময় | ui/today |
| 05-TodayDone | রাতে, সব লক্ষ্য পূরণ | ui/today |
| 06-TodayFull | আজ, পুরো পাতা | ui/today/TodayScreen.kt |
| 07-MarkSheet | নামাজ লেখা | ui/salah/SalahParts.kt |
| 08-Prayer | নামাজের সময় | ui/prayer/PrayerScreen.kt (TimesPanel), BasedOn.kt |
| 09-Salah | নামাজের হিসাব | ui/salah/SalahScreen.kt |
| 10-Qibla | কিবলা | ui/qibla/* |
| 11-QiblaFacing | কিবলামুখী হলে | ui/qibla/QiblaDial.kt |
| 12-Widget | ফোনের হোম স্ক্রিনে | widget/TodayWidget.kt, res/layout/widget_today.xml |
| 13-Quran | কুরআন | ui/quran/QuranHomeScreen.kt, LibraryTab.kt |
| 14-QuranStart | কুরআন, প্রথম দিন | same, nothing read yet |
| 15-Suras | সব সূরা | QuranHomeScreen.kt SuraList |
| 16-Juz | পারা | QuranHomeScreen.kt JuzList |
| 17-History | যা খুলেছেন | ui/quran/QuranHistoryScreen.kt |
| 18-Search | কুরআনে খোঁজ | ui/quran/QuranSearchScreen.kt |
| 19-Reader | পড়ার পাতা | ui/quran/ReaderScreen.kt, PageReader.kt |
| 20-Favorites | প্রিয় | LibraryTab.kt FavoritesTab |
| 21-AyahSheet | পুরো আয়াত | LibraryParts.kt AyahSheet, AyahActions |
| 22-ReaderBn | অনুবাদসহ পড়া | ui/quran/ReaderScreen.kt (with translation) |
| 23-ReaderSettings | পড়ার সেটিংস | ui/quran/ReaderSettings.kt |
| 24-Amal | আমল | ui/amal/AmalScreen.kt |
| 25-AmalEdit | আমল সম্পাদনা | ui/amal/AmalScreen.kt (editor) |
| 26-Counter | কাউন্টার | ui/today/CounterScreen.kt |
| 27-Progress | অগ্রগতি: খতম | ui/progress/ProgressScreen.kt |
| 28-Days | অগ্রগতি: প্রতিদিন | ui/progress/ProgressScreen.kt, CalendarCard.kt |
| 29-KhatmPlan | খতমের পরিকল্পনা | ui/progress/KhatmPlanScreen.kt |
| 30-Hijri | হিজরি ক্যালেন্ডার | ui/calendar/* |
| 31-Ramadan | রমজান, আগে | ui/ramadan/RamadanScreen.kt |
| 32-Fasting | রোজার হিসাব | ui/fasting/FastingScreen.kt |
| 33-Duas | কুরআনের দোয়া | ui/dua/DuaScreen.kt |
| 34-RamadanDay | রমজান, রোজার দিন | ui/ramadan/RamadanScreen.kt (FastPanel) |
| 35-FocusIntro | ফোকাস: প্রথম দেখা | ui/lock/LockScreen.kt |
| 36-FocusGoals | ধাপ ১: লক্ষ্য | ui/lock/LockScreen.kt |
| 37-FocusApps | ধাপ ২: অ্যাপ | ui/lock/LockScreen.kt |
| 38-FocusAllow | ধাপ ৩: অনুমতি | ui/lock/LockScreen.kt |
| 39-FocusReady | চালু হলো | ui/lock/LockScreen.kt |
| 40-Focus | দ্বীন ফোকাস, চালু | ui/lock/LockScreen.kt |
| 41-FocusDone | ফোকাস, লক্ষ্য পূরণ | ui/lock/LockScreen.kt |
| 42-FocusFix | ফোকাস, একটা ধাপ বাকি | ui/lock/LockScreen.kt |
| 43-FocusMode | কতটা শক্ত | ui/lock/LockScreen.kt |
| 44-FocusRules | বাড়তি নিয়ম | ui/lock/LockScreen.kt |
| 45-Gate | লক্ষ্য বাকি, অ্যাপ খুললে | ui/lock/GateScreen.kt |
| 46-GateDone | লক্ষ্য পূরণ হলে | ui/lock/GateScreen.kt (done) |
| 47-Pause | একটু থামা | ui/lock/GateScreen.kt PauseScreen |
| 48-More | সব ফিচার | ui/today/TodayParts.kt MoreToFind, as a page |
| 49-Settings | সেটিংস | ui/screens/Screens.kt, DataSection.kt |
| 50-Reminders | রিমাইন্ডার | ui/reminders/RemindersScreen.kt |
| 51-Adhan | আজান | ui/adhan/AdhanScreen.kt |
| 52-Welcome1 | শুরু ১: স্বাগতম | ui/OnboardingScreen.kt |
| 53-Welcome2 | শুরু ২: কুরআন | ui/OnboardingScreen.kt |
| 54-Welcome3 | শুরু ৩: আমল | ui/OnboardingScreen.kt |
| 55-Welcome4 | শুরু ৪: স্থান | ui/OnboardingScreen.kt |
| 56-About | Deen First সম্পর্কে | ui/screens/AboutScreens.kt |
| 57-TodayDark | আজ, ডার্ক | ui/today/TodayScreen.kt, Sky.kt |
| 58-QuranDark | কুরআন, ডার্ক | ui/quran/QuranHomeScreen.kt, LibraryTab.kt |
| 59-AmalDark | আমল, ডার্ক | ui/amal/AmalScreen.kt |
| 60-ProgressDark | অগ্রগতি: খতম, ডার্ক | ui/progress/ProgressScreen.kt |
| 61-PrayerDark | নামাজের সময়, ডার্ক | ui/prayer/PrayerScreen.kt (TimesPanel), BasedOn.kt |
| 62-FocusDark | দ্বীন ফোকাস, চালু, ডার্ক | ui/lock/LockScreen.kt |
| 63-TodayNight | ইংরেজি, রাত | ui/today |
| 64-TodayStart | প্রথম দিন | ui/today |
