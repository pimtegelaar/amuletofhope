# AmuletOfHope

A standalone Wear OS app that fills the watch display with the supplied amulet image. Rotating the watch crown or rotating bezel moves the image through the full hue wheel, changing the blue glow to red, green, yellow, orange, purple, and every color in between.

![Hue rotation preview](docs/hue-preview.jpg)

## Behavior

- Rotate the crown/bezel to change the hue.
- A light haptic tick occurs roughly every 30 degrees of hue rotation.
- The selected hue is remembered when the app is closed.
- The metal and other low-saturation details remain mostly neutral because the app uses a luminance-preserving hue matrix.

## Build and run

1. Open this folder in a recent stable Android Studio release.
2. Let Gradle sync and install Android SDK Platform 37 if Android Studio requests it.
3. Create or select a Wear OS emulator/device.
4. Run the `app` configuration.

Command line build (the lightweight included wrapper downloads Gradle 9.4.1 on first use):

```bash
./gradlew assembleDebug
```

The debug APK is produced at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Project details

- Application ID: `com.amuletofhope.app`
- Minimum SDK: 26
- Target/compile SDK: 37
- Android Gradle Plugin: 9.2.0
- Gradle: 9.4.1
- No runtime libraries are required; the app uses Android platform APIs and a custom `View`.

The included image asset was supplied for this project by the user.
