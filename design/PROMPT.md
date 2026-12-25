# Prompts for Claude Code

মোবাইল থেকে: Claude Code-এ `deen-first` repo বেছে নিচের prompt-গুলো একটা একটা করে দিন। ডিজাইন আছে `design/new-ui` branch-এ, prompt-এ সেটা বলা আছে।

এক ধাপের pull request দেখে merge করার পর পরের prompt দিন। একসঙ্গে সব দেবেন না।

## ০. শুরু (একবার)

```
The approved design is in the folder design/ on the branch design/new-ui of this repository. Run: git fetch origin design/new-ui. If design/ is not in your working copy, start your branch from origin/design/new-ui.

Read CLAUDE.md, then design/SPEC.md and design/SCREENS.md completely. Look at these pictures: design/screens/01-Today.jpg, 04-TodayMaghrib.jpg, 05-TodayDone.jpg, 13-Quran.jpg, 40-Focus.jpg, 45-Gate.jpg.

This design is final and approved. Your job is to build it in the existing app exactly as drawn, not to design. Do not change any rule, calculation, data or permission.

Do not write code yet. Tell me in Bangla:
1. which files each phase will touch,
2. anything in SPEC.md that does not fit the code as it is now,
3. anything the app can do today that would get lost.
Work in phases: 1 foundation, 2 Today, 3 Quran, 4 Deen Focus, 5 the rest, 6 final check. One branch and one pull request for each phase, every commit signed off (git commit -s). The first pull request brings the design/ folder into main.
```

## ০.৫. ফোনে test করার জন্য (একবার, ঐচ্ছিক)

```
I work only from my phone and have no computer to build on. Change .github/workflows/android.yml so that every pull request also uploads the Fdroid debug APK as a workflow artifact, kept for 7 days. Change nothing else in it. Then tell me in Bangla, step by step, how to download and install it on my phone.
```

## ১. ভিত্তি

```
If the folder design/ is missing: git fetch origin design/new-ui and take it from there.
Phase 1 of design/SPEC.md: sections 2, 3 and 4, and the opening() fix from section 6.
Change colours and shared components, build SkyDoor with previews for all six skies at share 0, 0.5 and 1, adapt ColorContrastTest as described, and remove opening() with its five uses. Do not rebuild whole screens yet; the app must stay usable.
Run the checks in section 10. Compare the SkyDoor previews with design/screens/01 to 05 and correct the differences. Answer in Bangla: what is done, what differs from the drawing, what you could not check.
```

## ২. হোম

```
If the folder design/ is missing: git fetch origin design/new-ui and take it from there.
Phase 2 of design/SPEC.md: section 5, screens 01 to 07, 57, 63, 64.
Open the picture and the HTML reference of each before you write. Sizes and colours come from the reference, not from estimation. After building, compare part by part (header, door, marks, goals, bar, rows, navigation), list every difference and fix it. Then run section 10. Answer in Bangla.
```

## ৩. কুরআন

```
If the folder design/ is missing: git fetch origin design/new-ui and take it from there.
Phase 3 of design/SPEC.md: section 6, screens 13 to 23 and 58.
The two Mushaf pages in the hero must be whole. Add a test that all words of pages 1, 2, 50, 94, 187 and 604 are drawn and no line is wider than its page. Same way of comparing and checking as in phase 2. Answer in Bangla.
```

## ৪. দ্বীন ফোকাস

```
If the folder design/ is missing: git fetch origin design/new-ui and take it from there.
Phase 4 of design/SPEC.md: section 7, screens 35 to 47 and 62.
Do not touch LockRules, LockController, the services or how rules become softer. Check every FocusState, every LockMode and every Hold: list for each what the user sees and why it is true. Same way of comparing and checking as in phase 2. Answer in Bangla, and give me a short list to try on my phone.
```

## ৫. বাকি সব

```
If the folder design/ is missing: git fetch origin design/new-ui and take it from there.
Phase 5 of design/SPEC.md: sections 8 and 9, all screens that are left, and the widget.
Same way of comparing and checking as in phase 2. Answer in Bangla.
```

## ৬. শেষ দেখা

```
If the folder design/ is missing: git fetch origin design/new-ui and take it from there.
Phase 6: go through design/SCREENS.md from the first to the last line. Compare each picture with the app and make a table: matches, differs (how), not checked. Fix what differs. Check Arabic from right to left, letters at 200 %, a 360 dp phone, TalkBack names and the dark theme. Update docs/DESIGN_SYSTEM.md, docs/APP_LOCK_UX_AND_BEHAVIOR.md and docs/CHANGELOG.md. Answer in Bangla.
```

## ফলাফল সাধারণ লাগলে

```
This does not match the design. Open design/screens/<FILE>.jpg and design/reference/<FILE>.html again. List at least ten concrete differences in size, distance, colour, weight and order between them and your code. Fix all of them, then compare once more. Do not simplify.
```
