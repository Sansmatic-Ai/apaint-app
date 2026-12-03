# APaint

A tiny gesture paint app for Android, built end-to-end by the **Auto Git** agent — no local Android SDK, no manual steps.

The agent wrote the app, opened a pull request, built the APK in GitHub Actions and installed it on the phone through the bridge.

## Features

- Draw with one finger; smooth quadratic strokes
- 10-colour palette
- Brush size slider (2–78 px)
- Eraser, undo and clear
- Save as PNG to `Pictures/APaint` (MediaStore, no storage permission on Android 10+)
- Zero third-party dependencies

## Project layout

```
app/src/main/java/com/sansmatic/apaint/
├── MainActivity.kt   # toolbar + save flow
└── DrawingView.kt    # touch handling and rendering
.github/workflows/android-debug.yml
```

## Build

The debug APK is built by the `Android Debug Build` workflow:

```bash
gh workflow run android-debug.yml
```

Or locally, with JDK 17 and the Android SDK installed:

```bash
gradle assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/app-debug.apk`.
