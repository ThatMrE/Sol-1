# Sol-1

**Sol-1 stands for day one.** It is a sobriety and habit tracker for Android where every streak is a living organism. It grows a ring at every milestone, drips your count onto the lock screen, and starts again from day one when you need it to.

Site: **[sol-1.netlify.app](https://sol-1.netlify.app)** · APK: **[latest release](https://github.com/ThatMrE/Sol-1/releases/latest/download/sol-1.apk)**

![Sol-1 in five steps: plant a tracker, set day one, add the lock screen widget, choose what it shows, use it on the home screen](assets/screens/showcase.webp)

---

## What it does

- **Days since.** Start a counter from the moment you decided: last drink, last cigarette, last anything. It counts up in days, hours, minutes and seconds.
- **Daily habits.** Gym, reading, meditation. Water it each day; miss one and the streak restarts, but the history stays.
- **I slipped.** A reset is logged, not hidden. A slip is compost, not failure: longest streak, total days and slip count stay on the card, and day one grows again from right now.
- **Milestones.** 1, 3, 7, 14, 21, 30, 60, 90, 100, 180, 200, 365 days and beyond.
- **The widget.** The same organism on your lock screen and home screen. Habit widgets get a *Water it* button so you never have to open the app. Tap the widget to open Sol-1; long-press it to change which tracker it shows.
- **Always current.** The count refreshes on the widget's own schedule and again just after midnight, after a reboot, and after time or time zone changes.
- **Private by design.** No account, no network, no analytics. Data lives on the phone in the app's DataStore.

## The look: biopunk

Bioinspired, organic and punk, as one visual system across the app, the widget, the icon and the site.

**Every tracker is an organism.** It grows one finished ring for each milestone reached, like a tree. The ring growing right now is a dotted track with a live magenta arc and a glowing tip. Mycelium creeps out from the core, spores drift past the edge, and the number drips. Every tracker id seeds its own shape and picks its own species color, so no two look alike.

| Stage | From day | | Stage | From day |
|---|---|---|---|---|
| Seed | 0 | | Heartwood | 180 |
| Spore | 1 | | Elder | 200 |
| Sprout | 3 | | Forest | 365 |
| Seedling | 7 | | Wildland | 500 |
| Rooted | 14 | | Ancient | 730 |
| Tendril | 21 | | Legend | 1000 |
| Bloom | 30 | | Myth | 1825 |
| Thicket | 60 | | Evergreen | 3650 |
| Canopy | 90 | | | |
| Grove | 100 | | | |

**Palette.** Soil black `#0B0E09` for the ground, bone `#EFE9D6` for xerox paper and text, spore magenta `#FF2D87` for growth and alarm. Each tracker takes one species color: acid lime `#BDFF2E`, biolume `#2EF2D0`, amber `#FFB224` or spore violet `#B07CFF`.

**Type.** Rubik Wet Paint for the dripping numerals, Anton for poster capitals, Special Elite for typed ledgers, Permanent Marker for scrawls.

**Punk.** Ransom-note names where every letter is its own scrap, torn xerox paper for ledgers and dialogs, tape on the corners, cut-corner stickers with hard offset shadows, grain over everything, and copy that talks like a zine.

## Install on a Pixel

1. Download `sol-1.apk` from the [latest release](https://github.com/ThatMrE/Sol-1/releases/latest/download/sol-1.apk) on the phone.
2. Open it. If Android says Chrome can't install apps, tap Settings and allow it for this install. If Play Protect warns, tap More details, then Install anyway. The build is signed with a debug key.
3. Open Sol-1 and plant a tracker.

### Put it on the lock screen

1. Settings, Display & touch, Lock screen, then turn on **Widgets on lock screen**.
2. Lock the phone, swipe to the widget page, tap **Add**, and pick **Sol-1**.
3. Long-press the widget to choose which tracker it shows. Add several if you track more than one thing.

The same widget works on the home screen: long-press the home screen, tap **Widgets**, and choose **Sol-1**.

## How it is built

```
android/                          Gradle project (open this folder in Android Studio)
  app/src/main/java/com/thatmre/sol1/
    art/     Seeded drawing library: organisms, ransom lettering, paper, tape, stickers
    data/    Models, streak maths, DataStore repository
    ui/      Compose app: theme, components, tracker cards, dialogs
    widget/  Glance widget, bitmap renderer, midnight refresh, widget picker
  app/src/main/res/font/          The four typefaces
assets/
  organism.js                     The same art library for the site
  fonts/                          Typefaces and their licenses
  screens/                        The five usage screens as images
tools/
  screens/                        Mockup page and renderer for the usage screens
  icon/                           Generates the icon from the same seeded blob maths
index.html                        The landing page at sol-1.netlify.app
.github/workflows/android.yml     Builds the APK on every push and publishes a release from master
```

**One drawing library, three places.** `assets/organism.js` and `art/Organism.kt` are line-for-line ports of each other. They use the same seeded random numbers (FNV-1a for the id, mulberry32 for the stream, so seed 42 starts 0.6011037519201636, 0.44829055899754167, 0.8524657934904099) in the same call order, so a tracker looks the same on the site, in the app and on the widget. Change one, change the other.

**Why the widget is a picture.** Widgets can't use custom fonts or free-form shapes. The widget draws its organism into a bitmap with the same code the app uses and hands it to Glance as an image, with a transparent tap strip over the sticker on habit widgets.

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

Kotlin, Jetpack Compose with Material 3, Glance for the widget, DataStore Preferences with kotlinx.serialization for storage. Min SDK 31, target SDK 35. No network access.

## Credits

Fonts: Rubik Wet Paint and Anton under the SIL Open Font License, Special Elite and Permanent Marker under Apache 2.0. See [assets/fonts/LICENSES.md](assets/fonts/LICENSES.md).
