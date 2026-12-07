# Madoka

Madoka is an Android video-player project built with Kotlin, Jetpack Compose, Material 3 and AndroidX Media3.

## Build APKs

Open **Actions → Android APK → Run workflow**. The workflow builds two separate APK artifacts:
- `Madoka-armeabi-v7a-debug.apk`
- `Madoka-arm64-v8a-debug.apk`

There is no universal APK. Builds use Java 17 and target Android API 36.

## Implemented in the current baseline

- Local video library using MediaStore, with runtime permission handling.
- Open an individual video through Android's document picker (persisted read permission).
- Search videos, switch grid/list layouts, and sort by newest/oldest.
- Local playback using AndroidX Media3 / ExoPlayer.
- Playback speed controls (0.5×–2×).
- Adjustable audio gain control (up to 2×; may distort audio).
- Cinematic Lighting backdrop generated from a still frame of the current video, with adjustable blur from 0–60 dp.
- Settings for library layout, sorting, Cinematic Lighting and keeping the screen awake.

## Not yet implemented

This baseline does **not** yet contain the planned native libmpv engine, a full hybrid Media3/libmpv engine selector, advanced subtitle styling/gestures, audio DSP, gesture-based brightness/volume, or a full device-folder browser. Those features require additional implementation and device testing; they are not represented as finished here.
