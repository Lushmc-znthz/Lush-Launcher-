package com.example.domain

import android.content.Context
import android.os.Build
import java.io.File

enum class DiagnosticStatus {
    READY,
    INSTALLED,
    MISSING,
    INCOMPATIBLE,
    ERROR
}

data class NativeLoadResult(
    val libraryName: String,
    val soname: String,
    val loaded: Boolean,
    val status: DiagnosticStatus,
    val detail: String,
    val error: String? = null
)

data class RuntimeEnvironmentConfig(
    val javaHome: String,
    val javaBinary: String,
    val path: String,
    val ldLibraryPath: String,
    val lwjglVersion: String,
    val lwjglLibraryPath: String,
    val rendererLibName: String,
    val libGlEsVersion: String,
    val envVars: Map<String, String>
)

/**
 * Real Android JNI / native library loader and environment builder.
 *
 * Loads the actual unmodified ARM64 open-source libraries bundled inside
 * app/src/main/jniLibs/arm64-v8a/ (Amethyst-Android v1.1.7 LGPL-3.0, HolyGL4ES MIT,
 * MobileGlues, LWJGL 3.3.3/3.4.1 BSD-3-Clause, OpenAL Soft LGPL-2.0+).
 */
object NativeBridgeLoader {

    private val loadedCache = mutableMapOf<String, NativeLoadResult>()

    fun requiredLwjglVersion(mcVersion: String): String {
        val parts = mcVersion.split(".").mapNotNull { it.takeWhile { ch -> ch.isDigit() }.toIntOrNull() }
        val major = parts.getOrNull(0) ?: 1
        val minor = parts.getOrNull(1) ?: 21
        val patch = parts.getOrNull(2) ?: 0
        return when {
            major >= 26 -> "3.4.1"
            major == 1 && minor >= 21 && patch >= 4 -> "3.3.3"
            major == 1 && minor >= 20 -> "3.3.2"
            major == 1 && minor >= 19 -> "3.3.1"
            major == 1 && minor >= 13 -> "3.2.2"
            else -> "2.9.4"
        }
    }

    fun requiredJavaMajor(mcVersion: String): Int {
        val parts = mcVersion.split(".").mapNotNull { it.takeWhile { ch -> ch.isDigit() }.toIntOrNull() }
        val major = parts.getOrNull(0) ?: 1
        val minor = parts.getOrNull(1) ?: 21
        val patch = parts.getOrNull(2) ?: 0
        return when {
            major >= 26 -> 25
            major == 1 && (minor >= 21 || (minor == 20 && patch >= 5)) -> 21
            major == 1 && minor >= 17 -> 17
            else -> 8
        }
    }

    fun resolveLwjglLibraryPath(context: Context, lwjglVersion: String): String {
        if (lwjglVersion == "3.4.1") {
            val dir = File(context.filesDir, "components/lwjgl-3.4.1-natives/arm64-v8a")
            if (dir.exists()) return dir.absolutePath
        }
        return context.applicationInfo.nativeLibraryDir ?: ""
    }

    fun tryLoadAll(forceRefresh: Boolean = false): List<NativeLoadResult> {
        if (!forceRefresh && loadedCache.isNotEmpty()) {
            return loadedCache.values.toList()
        }
        val targets = listOf(
            "bytehook" to "libbytehook.so",
            "pojavexec" to "libpojavexec.so",
            "exithook" to "libexithook.so",
            "pojavexec_awt" to "libpojavexec_awt.so",
            "ng_gl4es" to "libng_gl4es.so",
            "mobileglues" to "libmobileglues.so",
            "openal" to "libopenal.so",
            "awt_headless" to "libawt_headless.so",
            "awt_xawt" to "libawt_xawt.so",
            "freetype" to "libfreetype.so",
            "lwjgl" to "liblwjgl.so",
            "lwjgl_opengl" to "liblwjgl_opengl.so",
            "lwjgl_stb" to "liblwjgl_stb.so"
        )
        val results = targets.map { (lib, soname) ->
            val res = tryLoadSingle(lib, soname)
            loadedCache[lib] = res
            res
        }
        return results
    }

    private fun tryLoadSingle(libraryName: String, soname: String): NativeLoadResult {
        return try {
            System.loadLibrary(libraryName)
            NativeLoadResult(
                libraryName = libraryName,
                soname = soname,
                loaded = true,
                status = DiagnosticStatus.READY,
                detail = "Loaded via System.loadLibrary(\"$libraryName\")"
            )
        } catch (ule: UnsatisfiedLinkError) {
            val msg = ule.message ?: "Library not found in APK nativeLibraryDir"
            val status = when {
                msg.contains("wrong ELF", ignoreCase = true) ||
                    msg.contains("bad ELF", ignoreCase = true) ||
                    msg.contains("64-bit instead of 32-bit", ignoreCase = true) ||
                    msg.contains("32-bit instead of 64-bit", ignoreCase = true) -> DiagnosticStatus.INCOMPATIBLE
                msg.contains("not found", ignoreCase = true) ||
                    msg.contains("couldn't find", ignoreCase = true) -> DiagnosticStatus.MISSING
                else -> DiagnosticStatus.ERROR
            }
            NativeLoadResult(
                libraryName = libraryName,
                soname = soname,
                loaded = false,
                status = status,
                detail = "Not loaded (${Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"})",
                error = msg
            )
        } catch (t: Throwable) {
            NativeLoadResult(
                libraryName = libraryName,
                soname = soname,
                loaded = false,
                status = DiagnosticStatus.ERROR,
                detail = t.javaClass.simpleName,
                error = t.message
            )
        }
    }

    fun resolveRendererLib(rendererKey: String): String {
        return when (rendererKey.uppercase()) {
            "MOBILEGLUES", "ANGLE" -> "libmobileglues.so"
            else -> "libng_gl4es.so"
        }
    }

    fun buildEnvironment(
        context: Context,
        mcVersion: String,
        javaMajor: Int,
        rendererKey: String
    ): RuntimeEnvironmentConfig {
        val nativeDir = context.applicationInfo.nativeLibraryDir ?: ""
        val javaHomeDir = File(context.filesDir, "runtimes/java$javaMajor")
        val javaBin = File(javaHomeDir, "bin/java")
        val lwjglVer = requiredLwjglVersion(mcVersion)
        val lwjglNativeDir = resolveLwjglLibraryPath(context, lwjglVer)
        val rendererLib = resolveRendererLib(rendererKey)
        val ldPath = buildList {
            if (lwjglNativeDir.isNotBlank() && lwjglNativeDir != nativeDir) add(lwjglNativeDir)
            if (nativeDir.isNotBlank()) add(nativeDir)
            add(File(javaHomeDir, "lib").absolutePath)
            add(File(javaHomeDir, "lib/server").absolutePath)
            add(File(javaHomeDir, "lib/jli").absolutePath)
            add(File(javaHomeDir, "lib/aarch64").absolutePath)
            add(File(javaHomeDir, "lib/aarch64/server").absolutePath)
        }.distinct().joinToString(":")

        val env = linkedMapOf(
            "JAVA_HOME" to javaHomeDir.absolutePath,
            "PATH" to "${javaHomeDir.absolutePath}/bin:/system/bin:/system/xbin",
            "LD_LIBRARY_PATH" to ldPath,
            "HOME" to File(context.filesDir, "minecraft").absolutePath,
            "TMPDIR" to context.cacheDir.absolutePath,
            "LIBGL_ES" to "2",
            "LIBGL_MIPMAP" to "3",
            "LIBGL_NORMALIZE" to "1",
            "LIBGL_SHRINK" to "0",
            "LIBGL_NOINTOVLHACK" to "1",
            "LIBGL_NOERROR" to "1",
            "MESA_GL_VERSION_OVERRIDE" to "4.1",
            "POJAV_RENDERER" to if (rendererLib == "libmobileglues.so") "mobileglues" else "opengles2",
            "LUSH_LWJGL_VERSION" to lwjglVer,
            "LUSH_RENDERER_LIB" to rendererLib
        )

        return RuntimeEnvironmentConfig(
            javaHome = javaHomeDir.absolutePath,
            javaBinary = javaBin.absolutePath,
            path = env["PATH"].orEmpty(),
            ldLibraryPath = ldPath,
            lwjglVersion = lwjglVer,
            lwjglLibraryPath = lwjglNativeDir,
            rendererLibName = rendererLib,
            libGlEsVersion = env["LIBGL_ES"].orEmpty(),
            envVars = env
        )
    }
}
