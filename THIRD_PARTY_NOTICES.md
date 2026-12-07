# Third-party notices

Madoka includes **`dev.jdtech.mpv:libmpv:1.0.0`**, published from:

- Source repository: https://github.com/jarnedemeulemeester/libmpv-android
- Release: https://github.com/jarnedemeulemeester/libmpv-android/releases/tag/v1.0.0
- Maven Central: https://central.sonatype.com/artifact/dev.jdtech.mpv/libmpv/1.0.0

The upstream Kotlin wrapper and JNI integration source are under the MIT license. The AAR's native binaries include mpv and FFmpeg configured with GPL components, so the combined native distribution is GPL-3.0-or-later. Madoka is therefore distributed under GPL-3.0-or-later; see [LICENSE](LICENSE).

## Native components in upstream v1.0.0

| Component | Upstream version | License |
|---|---:|---|
| mpv | 0.41.0 | GPL-2.0-or-later |
| FFmpeg | 8.1 | GPL-3.0-or-later (GPL-enabled build) |
| libplacebo | 7.360.1 | LGPL-2.1-or-later |
| libass | 0.17.4 | ISC |
| Lua | 5.2.4 | MIT |
| Mbed TLS | 3.6.6 | Apache-2.0 |
| FreeType | 2.14.3 | FTL or GPL-2.0-or-later |
| fontconfig | 2.17.1 | permissive |
| FriBidi | 1.0.16 | LGPL-2.1-or-later |
| HarfBuzz | 14.1.0 | MIT |
| libunibreak | 6.1 | Zlib |
| dav1d | 1.5.3 | BSD-2-Clause |
| libxml2 | 2.15.2 | MIT |

The exact source revisions and build configuration for the native libraries are documented by the upstream project and its v1.0.0 release assets. Refer to that release for the corresponding source archives and detailed notices.

## Upstream wrapper license

The source repository's MIT license applies to the wrapper/JNI integration source, not to the separately licensed native libraries bundled in the AAR. The upstream MIT notice is available at:
https://github.com/jarnedemeulemeester/libmpv-android/blob/v1.0.0/LICENSE

Madoka application source code: Copyright (C) 2026 wdysln9-ux, licensed under GNU GPL-3.0-or-later.
