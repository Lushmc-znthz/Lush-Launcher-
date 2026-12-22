# LUSH LAUNCHER — Third-Party Open-Source Notices

**MADE BY LOOMINGLUSH | PROUDLY BUILT IN BANGLADESH**

LUSH LAUNCHER preserves its original branding, UI, controls, theme engine, character renderer, and launcher architecture. It integrates the following unmodified open-source ARM64 native runtime libraries and components:

| Component | Source Repository / Release | License |
| --- | --- | --- |
| **PojavExec & AWT Bridge** (`libpojavexec.so`, `libpojavexec_awt.so`, `libexithook.so`, `liblinkerhook.so`, `libawt_headless.so`, `libawt_xawt.so`, `libglxshim.so`, JNI stubs) | `https://github.com/AngelAuraMC/Amethyst-Android` (tag `1.1.7`) | **LGPL-3.0** |
| **OpenJDK 17, 21 & 25 ARM64 Runtimes** (`assets/components/jre17/`, `jre21/`, `jre25/`) | `https://github.com/AngelAuraMC/angelauramc-openjdk-build` (`download_jre17`, `download_jre21`, `download_jre25`) | **GPLv2 + Classpath Exception** |
| **HolyGL4ES Renderer** (`libng_gl4es.so`) | `https://github.com/AngelAuraMC/HolyGL4ES` / `https://github.com/ptitSeb/gl4es` | **MIT** |
| **MobileGlues Renderer** (`libmobileglues.so`) | `https://github.com/AngelAuraMC/Amethyst-Android` (tag `1.1.7`) | **LGPL-2.1 / MIT** (see upstream) |
| **LWJGL 3.3.3 & 3.4.1 Android Natives & JARs** (`liblwjgl*.so`, `libfreetype.so`, `assets/components/lwjgl3/3.3.3/`, `3.4.1/`, `lwjgl-3.4.1-natives/`) | `https://github.com/AngelAuraMC/lwjgl3` & `Amethyst-Android` (`1.1.7`) | **BSD-3-Clause** |
| **OpenAL Soft** (`libopenal.so`) | `https://github.com/AngelAuraMC/openal-soft` / `https://github.com/kcat/openal-soft` | **LGPL-2.0+** |
| **Caciocavallo 17** (`assets/components/caciocavallo17/`) | `https://github.com/AngelAuraMC/caciocavallo17` | **GPLv2 + Classpath Exception** |
| **SDL2 / SDL3** (`libSDL2.so`, `libSDL3.so`) | `https://github.com/libsdl-org/SDL` (via Amethyst-Android `1.1.7`) | **Zlib** |
| **ByteHook** (`libbytehook.so`) | `https://github.com/bytedance/bhook` | **MIT** |
| **JNA** (`libjnidispatch.so`) | `https://github.com/java-native-access/jna` | **Apache-2.0 / LGPL-2.1** |
| **Apache Commons Compress** | `org.apache.commons:commons-compress:1.27.1` | **Apache-2.0** |
| **Tukaani XZ for Java** | `org.tukaani:xz:1.10` | **0BSD (Public Domain)** |
| **LLVM C++ Runtime** (`libc++_shared.so`) | Android NDK | **Apache-2.0 with LLVM Exception** |

> Users receiving LUSH LAUNCHER binaries may obtain the corresponding source code for all LGPL/GPL components directly from the upstream repositories listed above.
