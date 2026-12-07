# Madoka

Madoka is an Android video player built with Kotlin, Jetpack Compose, AndroidX Media3 and native libmpv.

## Build APKs

Open **Actions → Android APK → Run workflow**. The workflow produces two separate APK artifacts:
- `Madoka-armeabi-v7a-debug.apk`
- `Madoka-arm64-v8a-debug.apk`

There is no universal APK. Builds use Java 17. The app's minimum Android version is Android 8.0 (API 26), required by the bundled libmpv Android library.

## Features

- Local video library through MediaStore with runtime permission handling.
- Open individual video files through Android's document picker and retain read access.
- Search, grid/list layouts, and newest/oldest sorting.
- Two selectable playback engines: **Media3/ExoPlayer** and **libmpv**.
- libmpv playback using the upstream Android MPVLib AAR, with FFmpeg decoding and libass subtitle rendering.
- Hardware decoding through MediaCodec where supported by the device.
- Playback speed control (0.5×–2×) on both engines.
- Audio amplification on both engines.
- Cinematic Lighting backdrop generated from a still frame, with adjustable blur from 0–60 dp.
- Keep-screen-awake setting.

## Licensing

Madoka is distributed under **GNU GPL-3.0-or-later** because it includes the Android libmpv native binary, which combines mpv with FFmpeg built with GPL components. See [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

The dependency is `dev.jdtech.mpv:libmpv:1.0.0`, from https://github.com/jarnedemeulemeester/libmpv-android. The upstream repository's wrapper and JNI source are MIT-licensed; the bundled native libraries have their own licenses, and the combined AAR is GPL-3.0-or-later. The upstream v1.0.0 release includes its corresponding source archives.

The corresponding source for Madoka is this public repository. The full corresponding source and license information for the bundled native dependency are linked in the third-party notices.

## Known limitations

- libmpv opens selected Android content URIs through a retained file descriptor. Providers that expose non-seekable streams may limit seeking.
- Hardware decoding depends on device codec support and may fall back to software decoding.
- Playback compatibility and performance still need physical-device testing on both ABIs.
- Advanced gesture controls, external subtitle-file selection, subtitle styling UI, and a dedicated folder browser are not implemented yet.
