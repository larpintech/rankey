# Rankey

An Android keyboard for passwords and PINs. The keys are in a new random order every time a field opens, so
finger positions and tap sounds no longer reveal what was typed. It works alongside your usual keyboard.

## Install

Needs Android 9 or later. With the phone connected and USB debugging on:

```bash
./gradlew :app:installPreview
```

Or copy `app/build/outputs/apk/preview/app-preview.apk` to the phone and open it. Then open Rankey, turn it on, and
choose it with the keyboard button whenever a password field is open.

## Build and test

Needs JDK 21 and the Android SDK (platform 36.1). Gradle finds JDK 21 by itself, even if a newer Java is your default.

```bash
./gradlew :core:test :app:lintDebug :app:assemblePreview
```

```bash
./gradlew :app:connectedDebugAndroidTest
```

The second command needs a device or emulator.

## Layout

- `core/`: shuffling and keyboard rules in plain Kotlin, with no Android code
- `app/`: the keyboard service (`RankeyIme`), its keys (`KeyboardPanel`) and the app's screens
- `index.html`: the earlier web test comparing normal and shuffled typing speed

## Privacy rules to keep

- No internet permission. The manifest strips it even if a library asks for it.
- Never store or log typed characters or layouts. The only saved data is the settings switches and whether the first-launch animation has played.
- Never reuse a layout after an entry is finished.

## What it does not protect against

- Someone who can see the key labels, directly, in a reflection or in a recording
- Password length, and repeated characters unless "Reshuffle after every tap" is on
- A compromised phone
- The lock screen PIN pad, which belongs to Android

The font is Atkinson Hyperlegible Next, under the licence in `licenses/`.
