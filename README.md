# DK-26

DK 26 is an original, offline Android football game project built with Kotlin and OpenGL ES 2.0. It uses procedural player geometry and fictional teams/players; it does not include online services or licensed FC Mobile assets.

## Current playable build

- Landscape Android match screen rendered with OpenGL ES.
- Virtual joystick for moving the controlled player.
- Touch buttons for short/through/long passes, crosses and several shot types.
- In-game elapsed-time display that pauses while the app is backgrounded.
- Procedurally generated footballers, basic running animations and ball physics.

Some controls are not yet backed by gameplay logic: defensive tackles, slide tackles, pressing AI, goalkeeper behavior, match rules and scoring UI are still work in progress. This repository is being extended in stages; the present build should not be described as a complete commercial football game.

## Build

Requirements: JDK 17, Android SDK platform 35 and Android build-tools 35.0.0.

```bash
gradle --no-daemon :app:assembleDebug
```

The Android APK is produced at `app/build/outputs/apk/debug/app-debug.apk`. The GitHub Actions workflow also builds a debug APK on pushes to `main` and manual workflow runs.
