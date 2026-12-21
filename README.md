# Sol-1

**Sol-1 stands for day one.** It is a sobriety and habit tracker for Android and iPhone. It shows one thing: your day count inside the growth rings of a tree, on your lock screen and home screen.

Site: **[sol-1.netlify.app](https://sol-1.netlify.app)** · Android: **[sol-1.apk](https://github.com/ThatMrE/Sol-1/releases/latest/download/sol-1.apk)** · iPhone: **[sol-1.ipa](https://github.com/ThatMrE/Sol-1/releases/latest/download/sol-1.ipa)** (sideload, see below)

![The app, a tracker's sheet, the lock screen widget, the live wallpaper and the home screen widget](assets/screens/showcase.webp)

---

## What it does

- **Days since.** Count up from the moment you decided: last drink, last cigarette, last anything.
- **Daily habits.** Check in each day. Miss one and the count starts again; the history is kept.
- **Start again.** A restart is logged, not hidden. Your longest run, total days and number of restarts are kept.
- **The widget.** Rings and a number, nothing else, on the lock screen and home screen. It keeps itself current: it refreshes on its own schedule and again just after midnight, after a reboot, and after time or time zone changes.
- **Private.** No account, no network access, no analytics. Data lives on the phone.

## The look

One picture, everywhere: a single spiral of growth rings with the number at its heart.

- **The spiral grows every day.** For about the first month the trunk grows outward. After that the rings pack closer, the way a tree's do.
- **No two trees match.** Each tracker seeds its own lumpy outline, its own good and lean years (wider and narrower rings), and its own lean to one side. Each takes one of four wood tones: birch, oak, moss or cedar.
- **The bud.** A small dot marks the growing tip of the spiral.
- **No words.** The widget and the app's main screen show only rings and numbers. The number is whole days, so a new tracker reads 0 until its first day is complete.

**Habits that are waiting.** A habit not yet checked in today shows its number quietly and its bud open. Tap the widget to check in; it then shows at full strength. Any other tap on a widget opens the app.

**Where the words are.** Tap a tree in the app to open a sheet with its name, its details and its actions: check in, start again, edit, delete. The plus adds a tracker. The widget picker lists trackers by name.

**Palette and type.** Ground `#0D0F0B`, number `#EDE6D6`, woods `#D8CDB4` `#C9A26B` `#9DB07A` `#C4876A`. One typeface for the number, Fraunces Light. Everything else uses the system typeface.

## Install on a Pixel

1. Download `sol-1.apk` from the [latest release](https://github.com/ThatMrE/Sol-1/releases/latest/download/sol-1.apk) on the phone.
2. Open it. If Android says Chrome can't install apps, tap Settings and allow it for this install. If Play Protect warns, tap More details, then Install anyway. The build is signed with a debug key.
3. Open Sol-1 and tap the plus.

**Updating.** A new APK installs over the old one and keeps your trackers: every build is signed with the same key (`android/sol1-debug.keystore`). Builds made before that key existed were each signed differently, so if Android says *App not installed* or *package conflicts with an existing package*, uninstall the old Sol-1 once and install again. Uninstalling deletes its trackers. A count can be re-entered with its original start date; a habit's check-in history can't.

### Put it on the lock screen

1. Settings, Display & touch, Lock screen, then turn on **Widgets on lock screen**.
2. Lock the phone, swipe to the widget page, tap **Add**, and pick **Sol-1**.
3. Long-press the widget to choose which tracker it shows.

The same widget works on the home screen: long-press the home screen, tap **Widgets**, and choose **Sol-1**.

### Or make it the wallpaper

Sol-1 is also a live wallpaper: one tree, a little below the middle of the screen so the clock stays clear, growing through the day.

1. In the app, tap a tree, then **Wallpaper**. The system preview opens.
2. Tap **Set wallpaper** and choose the home screen, the lock screen or both.

Tapping **Wallpaper** on another tree later swaps the tree straight away. The system wallpaper picker's settings for Sol-1 choose the tracker too. The wallpaper only redraws while it is on screen (once a minute, and whenever a tracker changes), and its tree's wood colour feeds the phone's Material You colours.

## Install on an iPhone

Sol-1 is not on the App Store, so an iPhone needs it signed with your own Apple ID. Two ways:

- **Sideload the release.** Download [`sol-1.ipa`](https://github.com/ThatMrE/Sol-1/releases/latest/download/sol-1.ipa) and install it with a sideloading tool such as Sideloadly or AltStore, signed in with your Apple ID. With a free Apple ID the signature lasts seven days, then the tool has to refresh it.
- **Build it yourself.** On a Mac with Xcode 26: `brew install xcodegen`, then `cd ios && xcodegen generate && open Sol1.xcodeproj`. Pick your team under Signing & Capabilities for both targets, change the bundle ids and the app group (`group.com.thatmre.sol1`) to ones your team owns if Xcode asks, and run on your phone.

Needs iOS 17 or newer. **Put it on the lock screen:** long-press the lock screen, tap **Customize**, then **Lock Screen**, tap the widget area and add **Sol-1** (round or rectangular). On the home screen it comes in small and medium. Long-press a widget and tap **Edit Widget** to choose its tracker. Tapping a habit that is waiting on today checks it in, as on Android.

**As the wallpaper.** iOS doesn't let apps set or animate the wallpaper, but Shortcuts can do it once a day. In Shortcuts, open **Automation**, tap **+**, choose **Time of Day** (say 00:01, daily, Run Immediately), then add the **Sol-1 wallpaper** action followed by **Set Wallpaper Photo** with the image it makes. Choose the lock screen, the home screen or both.

CI builds the iOS app for every pull request and runs its tests on an iPhone simulator: unit tests that check the drawing matches the site's to the decimal, and UI tests that add a count and start it again, add a habit and check it in, and delete the last tracker. It has not yet been run on a real iPhone; the widgets and the Shortcuts wallpaper are not covered by the tests.

## How it is built

```
android/                          Gradle project (open this folder in Android Studio)
  app/src/main/java/com/thatmre/sol1/
    art/     Rings.kt draws the spiral and the number; Basics.kt has the seeded randomness and palette
    data/    Models, streak maths, DataStore repository
    ui/      Compose app: the column of trees, the sheet, the dialogs
    widget/  Glance widget, bitmap renderer, midnight refresh, widget picker
    wallpaper/ Live wallpaper service and its tracker picker
ios/                              iPhone app and widget (project.yml for XcodeGen)
  Shared/    Rings.swift (the same spiral again), models, storage, App Intents, Fraunces
  Sol1/      SwiftUI app: the column of trees, the sheet, the editor
  Sol1Widget/ WidgetKit widget for the home and lock screens
assets/
  rings.js                        The same drawing code for the site
  fonts/                          Fraunces Light and its license
  screens/                        Screens of the app and widget
tools/
  screens/                        Mockup page and renderer for the screens
  icon/                           Generates the icon from the same spiral
index.html                        The landing page at sol-1.netlify.app
privacy.html                      Privacy policy
netlify.toml                      Security headers for the public site
LICENSE                           MIT
.github/workflows/build.yml       Builds the APK and the iOS app for every pull request, and publishes a release from master
```

**One drawing, four places.** `assets/rings.js`, `art/Rings.kt` and `ios/Shared/Rings.swift` are line-for-line ports of each other. They use the same seeded random numbers (FNV-1a for the id, mulberry32 for the stream; seed 42 starts 0.6011037519201636, 0.44829055899754167, 0.8524657934904099) in the same order, so a tracker looks the same on the site, on Android and on iPhone. Change one, change the others. `tools/icon/gen_icon.py` carries a third copy of the spiral for the icon.

**Why the widget is a picture.** Android widgets can't use a custom typeface or free-form shapes. The widget draws its tree into a bitmap with the same code the app uses and hands it to Glance as an image. The iOS widget does the same with Core Graphics.

### Building the app

Requirements: JDK 17, Android SDK with platform 36 and build-tools 36.0.0, Gradle 8.11.1 or newer.

```bash
cd android
gradle assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
```

CI does the same for every pull request and attaches `sol-1.apk` as an artifact, and builds the iOS app on macOS into an unsigned `sol-1.ipa`. Every push to `master` also publishes a GitHub release tagged `v1.1.<run>` carrying both.

### Regenerating images

```bash
python3 -m pip install fonttools
python3 tools/icon/gen_icon.py          # icon.svg and the Android icon layers

npm i playwright && npx playwright install chromium
node tools/screens/render.cjs           # assets/screens/*.webp
```

### Running the site locally

The site is plain static files. There is no install and no build.

```bash
python3 -m http.server 8000
```

Open [http://localhost:8000](http://localhost:8000) for the landing page and [http://localhost:8000/privacy.html](http://localhost:8000/privacy.html) for the privacy policy. The same pages are live at [https://sol-1.netlify.app](https://sol-1.netlify.app).

## Stack

Android: Kotlin, Jetpack Compose with Material 3, Glance for the widget, DataStore Preferences with kotlinx.serialization for storage. Min SDK 31, target SDK 35.

iOS: Swift, SwiftUI, WidgetKit with App Intents (widget configuration and tap-to-check-in), Core Graphics and Core Text for the drawing, an app group's shared defaults for storage. iOS 17 or newer.

## License

[MIT](LICENSE). Copyright 2026 Elliot Roth.

## Credits

Fraunces is used under the SIL Open Font License. See [assets/fonts/fraunces-OFL.txt](assets/fonts/fraunces-OFL.txt).
