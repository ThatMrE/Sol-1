# Store listings

Draft listings for Google Play and the App Store. The text and images are in the layout `fastlane supply` (Play) and `fastlane deliver` (App Store) read, so they can be uploaded by hand or by those tools later.

Nothing here has been submitted. Items marked **Decide** are yours to choose before you submit.

## Files

| | Google Play | App Store |
|---|---|---|
| Name | `metadata/android/en-US/title.txt` (30 max) | `metadata/en-US/name.txt` (30 max) |
| Short line | `short_description.txt` (80 max) | `subtitle.txt` (30 max), `promotional_text.txt` (170 max) |
| Description | `full_description.txt` (4000 max) | `description.txt` (4000 max) |
| Keywords | none (Play reads the description) | `keywords.txt` (100 max, no words from the name or subtitle) |
| URLs | entered in the console | `support_url.txt`, `marketing_url.txt`, `privacy_url.txt` |
| Screenshots | `images/phoneScreenshots/` 5 × 1080×1920 | `screenshots/en-US/` 5 × 1320×2868 (6.9-inch iPhone) |
| Other images | `images/featureGraphic.jpg` 1024×500, `images/icon.png` 512×512 | the icon comes from the app build |

All lengths are checked. Regenerate the images with `node tools/store/render.cjs` (needs Playwright). The screens are drawn by `tools/screens/screens.html` with the same ring code the app uses (`assets/rings.js`), in a mockup of the phone. They are not captures from a running app. Both stores accept that, but they must show the app as it is. Swap in real simulator or emulator captures before you submit if you want them exact.

## Decide

- **Name.** The drafts use `Sol-1: Day One` on both stores. `Sol-1` alone is shorter but harder to find and may already be taken on the App Store, where names are unique. App Store Connect tells you when you reserve the name.
- **Contact email.** Both stores require one, and Play shows it publicly. Use an address you are happy to publish. It is not in these files.
- **Support URL.** Drafted as the GitHub issues page. Change it if you'd rather not take support there.
- **Price.** Drafted as free, with no in-app purchases.
- **Category.** Health & Fitness on both stores. Lifestyle is the alternative if you want to stay clear of health review rules.
- **Copyright line (App Store).** For example `2026 Elliot Roth`.

## Privacy

Privacy policy: `https://sol-1.netlify.app/privacy.html`. The page is in pull request #14 and goes live when that merges. Both stores check the URL works.

**Play, Data safety form.**
- Does your app collect or share any of the required user data types? **No.**
- The app has no network permission, so nothing can leave the phone. Android's own backup (`allowBackup="true"`) copies app data to the user's Google account. That is the system's backup, not collection by the developer, so it is normally not declared. Check Google's current Data safety help if the form asks.

**App Store, App Privacy.** Data Not Collected. The app's privacy manifest (`ios/Shared/PrivacyInfo.xcprivacy`, in #14) says the same and lists the one required-reason API it uses: UserDefaults, reasons CA92.1 and 1C8F.1 (the app group shared with the widget).

## Content rating

**Play (IARC questionnaire).** Category: reference, news or educational? No; choose **Utility, productivity, communication or other**. Then:
- Violence, sexuality, language, controlled substances, gambling: **No** to each. The app does not show or sell drugs, alcohol or tobacco. The user types a tracker's name; the app has no other content.
- User-generated content shared with others, chat, location sharing, purchases: **No**.

Expect the lowest rating (PEGI 3, Everyone).

**App Store age rating.** Answer **None** to every content item, **No** to unrestricted web access, user-generated content, messaging, gambling and loot boxes, and **No** to medical or treatment information. Expect 4+.

**Target audience (Play).** 18 and over. This keeps the app outside the Families rules, which fits a sobriety tracker.

## Other Play declarations

- **Ads:** No ads.
- **App access:** All functionality is available without special access (no login).
- **Health apps declaration:** if asked, choose the option closest to addiction or habit tracking, and say the app gives no medical advice and does not use Health Connect.
- **Government, financial, news, COVID apps:** No.
- **Testing before production.** A new personal developer account must run a closed test with at least 12 testers who stay opted in for 14 days before production access opens. Plan for this first.

## App Review notes (App Store)

Paste into *Notes* under App Review Information:

> Sol-1 is an offline counter. Tap + to add a tracker (for example "Sober", days since a date, or a daily habit). Tap a tree to open its sheet with Check in, Start again, Edit and Delete. Widgets: Lock Screen (round, rectangular) and Home Screen (small, medium); long-press a widget and choose Edit Widget to pick its tracker. The "Sol-1 wallpaper" Shortcuts action makes an image of a tree for Set Wallpaper Photo. No account, no network access, no data collected.

No demo account is needed.

## How the two platforms differ

The descriptions say different things about the wallpaper on purpose:

- **Android** has a real live wallpaper. It redraws while on screen and its wood colour feeds Material You.
- **iPhone** cannot let apps set the wallpaper. The app offers a Shortcuts action instead, run once a day by an automation.

Both descriptions end with: "Sol-1 is a counter, not treatment." Keep that line. Both stores look harder at apps that seem to promise recovery outcomes.

## Before you can submit

1. Merge #13, then #14 (target API 36, Xcode 26 SDK, privacy manifest, privacy page, Play bundle step).
2. **Play:** create the app in Play Console, make an upload key, and add the four `SOL1_UPLOAD_*` secrets to the repository. CI then builds `sol-1-play-bundle`. Upload it to a closed test track, recruit 12 testers, and wait 14 days.
3. **App Store:** register the bundle ids `com.thatmre.sol1` and `com.thatmre.sol1.widget` and the app group `group.com.thatmre.sol1`, create the app in App Store Connect, then add signing and an upload step to CI (an App Store Connect API key as a secret). Upload to TestFlight, then submit.
