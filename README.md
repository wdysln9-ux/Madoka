# Madoka

Madoka is an Android video player built with Kotlin, Jetpack Compose, AndroidX Media3 and libmpv.

## Build APKs

Open **Actions → Android APK → Run workflow**. The workflow builds two separate APK artifacts:
- `Madoka-armeabi-v7a-debug.apk`
- `Madoka-arm64-v8a-debug.apk`

There is no universal APK. Builds use Java 17 and target Android API 36.

## Included features

- Local video library through MediaStore, with runtime permission handling.
- Open individual video files through Android's document picker, retaining read access.
- Search, grid/list layouts, and newest/oldest sorting.
- Two playback engines selectable in the player: **Media3/ExoPlayer** and **libmpv**.
- libmpv bundles FFmpeg and libass subtitle rendering, with MediaCodec hardware decoding where supported.
- Playback speed control (0.5×–2×) on both engines.
- Audio boost on Media3 and volume amplification on mpv.
- Cinematic Lighting backdrop generated from a still frame, with adjustable blur from 0–60 dp.
- Keep-screen-awake setting.

## Licensing

Madoka is distributed under **GNU GPL-3.0-or-later** because the Android libmpv native bundle combines mpv and FFmpeg configured with GPL components. See [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

The libmpv Kotlin wrapper/JNI source is Apache-2.0, and its upstream project includes additional third-party components with their own licenses. Their notices are reproduced in `THIRD_PARTY_NOTICES.md`. Upstream project: https://github.com/yuroyami/libmpv-kotlin-multiplatform

The corresponding source for Madoka is this public repository. Upstream native dependency source archives are published alongside the binaries in the libmpv project's GitHub releases.

## Known limitations

- The selected Android document provider may expose a pipe rather than a seekable file. libmpv can play these as a stream, but seeking depends on the provider.
- Actual playback compatibility and performance still need testing on physical devices for both ABIs.
- Advanced gesture controls, external subtitle file selection, subtitle styling UI, and a dedicated folder browser are not yet implemented.
