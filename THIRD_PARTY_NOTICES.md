# Third-party notices

Madoka includes **`dev.jdtech.mpv:libmpv:1.1.0`**, published from:

- Source repository: https://github.com/jarnedemeulemeester/libmpv-android
- Release: https://github.com/jarnedemeulemeester/libmpv-android/releases/tag/v1.1.0
- Maven Central: https://central.sonatype.com/artifact/dev.jdtech.mpv/libmpv/1.1.0

The upstream Kotlin wrapper and JNI integration source are under the MIT license. The AAR's native binaries include mpv and FFmpeg configured with GPL components, so the combined native distribution is GPL-3.0-or-later. Madoka is therefore distributed under GPL-3.0-or-later; see [LICENSE](LICENSE).

## Native components in upstream v1.1.0

| Component | Upstream version | License |
|---|---:|---|
| mpv | 0.42.0 | GPL-2.0-or-later |
| FFmpeg | 9.0.2 | GPL-3.0-or-later (GPL-enabled build) |
| libplacebo | 7.387.0 | LGPL-2.1-or-later |
| libass | 0.17.5 | ISC |
| Lua | 5.2.4 | MIT |
| curl | 8.23.0 | curl license (MIT-like) |
| Mbed TLS | 3.6.7 | Apache-2.0 |
| FreeType | 2.15.0 | FTL or GPL-2.0-or-later |
| fontconfig | 2.18.3 | permissive |
| FriBidi | 1.0.18 | LGPL-2.1-or-later |
| HarfBuzz | 15.1.0 | MIT |
| libunibreak | 8.0 | Zlib |
| dav1d | 1.5.4 | BSD-2-Clause |
| libxml2 | 2.15.4 | MIT |

The exact source revisions and build configuration for the native libraries are documented by the upstream project and its v1.1.0 release assets. Refer to that release for the corresponding source archives and detailed notices.

## Upstream wrapper license

The source repository's MIT license applies to the wrapper/JNI integration source, not to the separately licensed native libraries bundled in the AAR. The upstream MIT notice is available at:
https://github.com/jarnedemeulemeester/libmpv-android/blob/v1.1.0/LICENSE

Madoka application source code: Copyright (C) 2026 wdysln9-ux, licensed under GNU GPL-3.0-or-later.
