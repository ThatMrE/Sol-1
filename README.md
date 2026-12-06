# Sol-1

**Sol-1 stands for day one.** It is a sobriety and habit tracker for Android. It shows one thing: your day count inside the growth rings of a tree, on your lock screen and home screen.

Site: **[sol-1.netlify.app](https://sol-1.netlify.app)** · APK: **[latest release](https://github.com/ThatMrE/Sol-1/releases/latest/download/sol-1.apk)**

![The app, a tracker's sheet, the lock screen widget and the home screen widget](assets/screens/showcase.webp)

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

## How it is built

```
android/                          Gradle project (open this folder in Android Studio)
  app/src/main/java/com/thatmre/sol1/
    art/     Rings.kt draws the spiral and the number; Basics.kt has the seeded randomness and palette
    data/    Models, streak maths, DataStore repository
    ui/      Compose app: the column of trees, the sheet, the dialogs
    widget/  Glance widget, bitmap renderer, midnight refresh, widget picker
    wallpaper/ Live wallpaper service and its tracker picker
assets/
  rings.js                        The same drawing code for the site
  fonts/                          Fraunces Light and its license
  screens/                        Screens of the app and widget
tools/
  screens/                        Mockup page and renderer for the screens
  icon/                           Generates the icon from the same spiral
index.html                        The landing page at sol-1.netlify.app
.github/workflows/android.yml     Builds the APK on every push and publishes a release from master
```

**One drawing, three places.** `assets/rings.js` and `art/Rings.kt` are line-for-line ports of each other. They use the same seeded random numbers (FNV-1a for the id, mulberry32 for the stream; seed 42 starts 0.6011037519201636, 0.44829055899754167, 0.8524657934904099) in the same order, so a tracker looks the same on the site, in the app and on the widget. Change one, change the other. `tools/icon/gen_icon.py` carries a third copy of the spiral for the icon.

**Why the widget is a picture.** Widgets can't use a custom typeface or free-form shapes. The widget draws its tree into a bitmap with the same code the app uses and hands it to Glance as an image.

### Building the app

Requirements: JDK 17, Android SDK with platform 35 and build-tools 35.0.0, Gradle 8.9 or newer.

```bash
cd android
gradle assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
```

CI does the same on every push and attaches `sol-1.apk` as an artifact. Every push to `master` also publishes a GitHub release tagged `v1.0.<run>`.

### Regenerating images

```bash
python3 -m pip install fonttools
python3 tools/icon/gen_icon.py          # icon.svg and the Android icon layers

npm i playwright && npx playwright install chromium
node tools/screens/render.cjs           # assets/screens/*.webp
```

### Running the site locally

It is plain static files.

```bash
python3 -m http.server 8000
```

## Stack

Kotlin, Jetpack Compose with Material 3, Glance for the widget, DataStore Preferences with kotlinx.serialization for storage. Min SDK 31, target SDK 35.

## Credits

Fraunces is used under the SIL Open Font License. See [assets/fonts/fraunces-OFL.txt](assets/fonts/fraunces-OFL.txt).
