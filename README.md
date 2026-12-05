# Wear OS activity tile

A Wear OS **tile** (the card you reach by swiping from the watch face) that shows today's
**steps**, **active minutes** and **calories** as three large, white, bold numbers, centered on a
black screen. Above each number is a small bold label in its own color: `STEG` (blue),
`RÖRELSE` (green) and `KALORIER` (red). The labels are in Swedish; change them in
`StegTileService.java` if you want another language.

<img src="docs/images/tile-preview.svg" width="320" alt="Preview of the tile: a round black screen with STEPS 7 842 in blue and white, MOVE 38 in green and white, CALORIES 312 in red and white">

*Preview with sample data and English labels. It shows the layout of the tile, not a photo or
screenshot of a real watch. The app itself currently uses the Swedish labels.*

Built for a Samsung Galaxy Watch (SM-L705F, Wear OS 6) with `androidx.wear.tiles`, ProtoLayout
and Health Services.

> **Status: early, partly working.** The tile builds, installs and renders correctly on a real
> watch. Not everything is filled in yet. Read [What works and what does not](#what-works-and-what-does-not)
> before you use it.

## What works and what does not

| Value | State |
|---|---|
| **Steps** | Real data from the hardware step counter (`TYPE_STEP_COUNTER`). The counter only counts up since boot, so the app stores the last reading and adds the difference. Steps taken *before* the first reading cannot be known, so the tile shows `–` on the first day and counts properly from the next day. |
| **Calories** | Real data from Health Services (`CALORIES_DAILY`, passive monitoring). Shows `–` until the watch delivers the first data point of the day. Not yet verified against Samsung Health's own total. |
| **Active minutes (RÖRELSE)** | **Always `–`.** Health Services 1.1.0 has no data type for active minutes. `ACTIVE_EXERCISE_DURATION_TOTAL` exists but measures workout time, which would give a wrong number, so it is not used. |

The tile never shows made-up numbers. If a value is unknown, it shows `–`.

Other things to know:

- Layout was checked with a screenshot from the watch. How large the numbers get with a big
  system font (font scale 1.3 on the test watch) was not checked with real digits.
- Samsung's tile picker may not list sideloaded tiles. See [Add the tile](#add-the-tile).
- The manifest still declares `BODY_SENSORS` and `BODY_SENSORS_BACKGROUND`, but the app does not
  request them. They are only needed for heart rate, and requesting them made the permission
  dialog close by itself on the test watch. They can probably be removed from the manifest.
- The package name is `com.example.stegtile`. Change `applicationId` and `namespace` in
  `app/build.gradle.kts` before you publish your own build.

## Requirements

- JDK 17
- Android SDK with platform 36 and build-tools 36.0.0 (`ANDROID_SDK_ROOT` set, or
  `sdk.dir` in `local.properties`)
- Gradle 8.11.1 (the Gradle wrapper is not included; see below)
- A Wear OS 3+ watch (`minSdk` 30) with wireless debugging, for installing

## Build

The wrapper jar is a binary and is not in the repo. Generate it once with a local Gradle 8.11.1:

```sh
gradle wrapper --gradle-version 8.11.1
./gradlew assembleDebug
```

Or just run `gradle assembleDebug` with Gradle 8.11.1. The APK ends up in
`app/build/outputs/apk/debug/app-debug.apk`. Android Gradle Plugin is 8.7.3.

## Install

1. On the watch: Settings → Developer options → **Wireless debugging** (the watch must be on
   Wi-Fi). The watch shows two different ports with the same IP: the *connection* port on the
   main screen, and a separate *pairing* port and code under "Pair new device".
2. Pair once, then connect:

   ```sh
   adb pair <ip>:<pairing-port>        # enter the code shown on the watch
   adb connect <ip>:<connection-port>
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

3. Open the app **Steg** from the watch's app menu once and tap **Allow** for physical activity.
   Do not grant permissions with `pm grant`; let the watch ask you. The button can sit below the
   edge of the round screen, so scroll down. Opening the app also starts the calorie
   monitoring.

Wireless debugging turns itself off when the watch goes to sleep, so connect again if `adb`
says *Connection refused*. Turn it off when you are done.

## Add the tile

First try the normal way: long-press the watch face, swipe to the tiles, and add **Steg**.
On the test watch the Samsung picker did not list sideloaded tiles, so a debug broadcast was
used instead. It is an undocumented system action and may differ between watches and Wear OS
versions:

```sh
adb shell am broadcast -a com.google.android.wearable.app.DEBUG_SURFACE \
  --es operation add-tile --ecn component com.example.stegtile/.StegTileService
```

On the test watch the tile was placed first in the list, and a requested position was ignored.

## How it works

| File | Job |
|---|---|
| `StegTileService.java` | The tile. Black background, three centered blocks (colored 15 sp label, white bold 44 sp value), refresh hint every 15 minutes. |
| `StepCounter.java` | Reads `TYPE_STEP_COUNTER`, stores the last reading in `SharedPreferences` and keeps today's total. |
| `StegPassiveService.java` | Receives `CALORIES_DAILY` points from Health Services and sums today's calories. |
| `PermissionActivity.java` | The launcher activity (app name "Steg"). Asks for activity recognition and registers the passive calorie listener. |
| `Fmt.java` | Number formatting, e.g. `7842` → `7 842`, and the `–` placeholder. |

Colors are constants at the top of `StegTileService.java`. They are approximations of the colors
Samsung Health uses for its activity rings (blue for steps, green for active time, red for
calories), not exact values taken from the app.

## Contributing

Issues and ideas are welcome, especially a reliable source for active minutes on Wear OS and a
way to get a complete daily step count without waiting a day.

## License

MIT. See [LICENSE](LICENSE).
