# LUSH LAUNCHER — Native Minecraft Java Runtime Integration Guide

**MADE BY LOOMINGLUSH | PROUDLY BUILT IN BANGLADESH**

## 1. Root Cause of `RUNTIME MISSING`

This AI Studio build container includes Android SDK `build-tools`, `cmdline-tools`, `platforms`, and `platform-tools`, **without**:
- Android NDK (`$ANDROID_SDK_ROOT/ndk` missing)
- CMake / Ninja (`NO_CMAKE`)
- C/C++ cross-compilers (`gcc` / `clang` absent)
- Prebuilt native libraries (`app/src/main/jniLibs/` and `app/src/main/cpp/` do not exist)
- Android Emulator / ADB for live gameplay execution

Therefore, inside this environment, **LUSH LAUNCHER** cannot legally or technically compile OpenJDK/GL4ES/LWJGL3/PojavExec `.so` binaries or execute Minecraft Java inside the APK. No fake `.so` binaries are shipped, and the preflight check truthfully reports `RUNTIME MISSING` until real ELF-verified libraries are present in `nativeLibraryDir`.

---

## 2. Evaluated Open-Source Android Minecraft Runtimes

| Project | Status (2025–2026) | Repository | Core License | Notes |
| --- | --- | --- | --- | --- |
| **PojavLauncher** | **Archived** (Sept 2025) | `PojavLauncherTeam/PojavLauncher` | LGPL-3.0 | Read-only historical reference |
| **Amethyst-Android** | **Active successor** | `AngelAuraMC/Amethyst-Android` | LGPL-3.0 | Official continuation of PojavLauncher/Boardwalk architecture |

### Key Upstream Component Licenses
To comply with open-source obligations, preserve notices and publish corresponding source code for LGPL/GPL components:
- **Execution Bridge (`libpojavexec.so` / `libamethystexec.so`)**: LGPL-3.0 (`AngelAuraMC/Amethyst-Android`)
- **OpenJDK 8 / 17 / 21 (`libjvm.so`, JRE image)**: GPLv2 + Classpath Exception (Azul Zulu / Adoptium ARM64)
- **Caciocavallo / AWT Bridge (`libawt_xawt.so`)**: GPLv2 + Classpath Exception (`PojavLauncherTeam/caciocavallo`)
- **GL4ES (`libgl4es.so`)**: MIT (`ptitSeb/gl4es`)
- **LWJGL 3 Android Natives (`liblwjgl.so`, `liblwjgl_opengl.so`, `liblwjgl_stb.so`)**: BSD-3-Clause (`PojavLauncherTeam/lwjgl3`)
- **GLFW Bridge (`libglfw.so`)**: Zlib
- **OpenAL Soft (`libopenal.so`)**: LGPL-2.0+ (`kcat/openal-soft`)

---

## 3. Required Environment (Local Linux / macOS Build Machine)

1. Android Studio (latest stable) with **Android NDK r26d / r27+** and **CMake 3.22.1+**
2. JDK 17+ (`JAVA_HOME`)
3. At least 25 GB free disk space (for OpenJDK + Mesa/GL4ES + NDK toolchains)
4. Physical ARM64 Android device (`arm64-v8a`, Android 8.0+ / API 26+, 4+ GB RAM recommended) for Phase 8 gameplay tests

---

## 4. Expected Native Library Layout

Place **only genuine NDK-compiled ELF binaries** under:

```
app/src/main/jniLibs/
├── arm64-v8a/
│   ├── libpojavexec.so      # Execution & JNI bridge (from Amethyst-Android)
│   ├── libgl4es.so          # OpenGL ES 2/3 -> Desktop GL translation
│   ├── liblwjgl.so          # LWJGL 3 core native
│   ├── liblwjgl_opengl.so   # LWJGL 3 OpenGL bindings
│   ├── liblwjgl_stb.so      # LWJGL 3 font/image bindings
│   ├── libglfw.so           # Android SurfaceView / input bridge
│   ├── libopenal.so         # OpenAL Soft audio
│   └── libawt_xawt.so       # Headless AWT for modloader installers
└── x86_64/                  # Optional emulator / ChromeOS build
    └── ...
```

OpenJDK runtime archives (`jre8`, `jre17`, `jre21` per target ABI) must be packaged either as:
- APK assets / Android App Bundle **Play Asset Delivery** packs (Play-compliant static delivery), OR
- Direct/sideloaded build distribution outside Google Play (note: **Google Play strictly prohibits Dynamic Code Loading (DCL)** of downloaded executable `.so`/`.dex`/`.jar` binaries at runtime).

---

## 5. Step-by-Step Native Integration Checklist

1. **Clone Amethyst-Android** in a separate workspace for reference:
   ```bash
   git clone https://github.com/AngelAuraMC/Amethyst-Android.git
   ```
2. **Import the runtime module (`jre_lwjgl3glfw` + `app_pojavlauncher` native CMake targets)** as a dedicated Gradle module (e.g., `:lush-runtime`) preserving **LUSH LAUNCHER**'s package, UI, Compose screens, and branding.
3. **Configure `app/build.gradle.kts`** with:
   - `externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt") } }`
   - `ndk { abiFilters += listOf("arm64-v8a", "x86_64") }`
4. **Bundle Caciocavallo JARs & LWJGL3 Android JARs** matching the version manifest (`javaMajor = 8 | 17 | 21`).
5. **Connect `SurfaceView` / `TextureView` lifecycle** in a dedicated `GameSurfaceActivity` to `ANativeWindow` via JNI (`libpojavexec.so`) and feed touch/virtual mouse/keyboard events from LUSH LAUNCHER's existing `HudAndControlsScreen` layout JSON.
6. **Replace `prepareLaunchOnly()` dialog handoff** with launching `GameSurfaceActivity` **only when** `RuntimeEngineManager.inspectRuntime(context, javaMajor).canLaunchInProcess == true`.
7. **Build & Verify**:
   ```bash
   ./gradlew assembleDebug
   ```
   Open **Settings → Native Java Runtime Audit** in LUSH LAUNCHER — every required library will automatically switch from `MISSING` to `VERIFIED` once real ELF headers are found in `nativeLibraryDir`.

---

## 6. Physical Device Test Matrix (Phase 8 — NOT YET EXECUTED)

Run these tests manually on physical Android devices after completing Section 5:

| Test Case | MC Version | Java | Expected Result | Current Status |
| --- | --- | --- | --- | --- |
| 1. Vanilla Launch | 1.21.4 | OpenJDK 21 | Main menu opens, world loads | **NOT RUN** (no runtime/device here) |
| 2. Vanilla Latest | 1.21.11 | OpenJDK 21 | Main menu opens, world loads | **NOT RUN** (no runtime/device here) |
| 3. Modded Launch | Fabric | OpenJDK 21 | KnotClient launches, mods active | **NOT RUN** (no runtime/device here) |
| 4. Controls | Touch + Mouse + KB | — | Camera, movement, inventory work | **NOT RUN** |
| 5. Lifecycle | Exit & Relaunch | — | Clean shutdown, instant relaunch | **NOT RUN** |

> **Honesty Commitment**: LUSH LAUNCHER never ships mock `.so` binaries, never hides `RUNTIME MISSING`, and never reports a successful Minecraft gameplay test until the real game menu and world have opened on hardware.
