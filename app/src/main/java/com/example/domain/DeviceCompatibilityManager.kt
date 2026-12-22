package com.example.domain

import android.app.ActivityManager
import android.content.Context
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.os.Build
import android.os.StatFs
import android.view.WindowManager

data class DeviceCompatibilityProfile(
    val deviceModel: String,
    val androidRelease: String,
    val apiLevel: Int,
    val primaryAbi: String,
    val supportedAbis: List<String>,
    val is64Bit: Boolean,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val recommendedHeapMb: Int,
    val totalStorageGb: Float,
    val freeStorageGb: Float,
    val resolutionPx: String,
    val refreshRateHz: Int,
    val gpuVendor: String,
    val gpuRenderer: String,
    val glEsVersionString: String,
    val glEsMajorMinor: String,
    val recommendedRenderer: String,
    val recommendedProfile: String,
    val compatibilityNotes: List<String>
)

/**
 * Probes real hardware, ABI, memory, storage, display, and OpenGL ES / GPU capabilities
 * independently per device without assuming fixed flagship specs.
 *
 * Uses a tiny offscreen EGL14 pbuffer context to query GL_VENDOR / GL_RENDERER / GL_VERSION
 * safely, falling back to ActivityManager.deviceConfigurationInfo if EGL is unavailable.
 */
object DeviceCompatibilityManager {

    private var cachedGpuInfo: Triple<String, String, String>? = null

    fun inspect(context: Context): DeviceCompatibilityProfile {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val availRamMb = memInfo.availMem / (1024L * 1024L)

        val stat = StatFs(context.filesDir.absolutePath)
        val totalStorageGb = stat.totalBytes / (1024f * 1024f * 1024f)
        val freeStorageGb = stat.availableBytes / (1024f * 1024f * 1024f)

        val abis = Build.SUPPORTED_ABIS.toList()
        val primaryAbi = abis.firstOrNull() ?: "unknown"
        val is64Bit = Build.SUPPORTED_64_BIT_ABIS.isNotEmpty()

        val glEsMajorMinor = am.deviceConfigurationInfo.glEsVersion ?: "2.0"
        val (gpuVendor, gpuRenderer, glVersionStr) = probeGpuInfo(glEsMajorMinor)

        val (resStr, hz) = readDisplayInfo(context)
        val recommendedHeapMb = computeRecommendedHeapMb(totalRamMb, is64Bit)
        val recommendedRenderer = selectRecommendedRenderer(gpuVendor, gpuRenderer, glEsMajorMinor)
        val recommendedProfile = when {
            !is64Bit || totalRamMb < 3500L -> "LOW_END"
            totalRamMb >= 7000L && Build.VERSION.SDK_INT >= 29 -> "HIGH_PERF"
            else -> "BALANCED"
        }

        val notes = buildList {
            if (!is64Bit) {
                add("32-bit ABI ($primaryAbi) detected: modern Minecraft 1.18+ requires 64-bit JVM for stable memory allocation.")
            }
            if (totalRamMb < 3000L) {
                add("Low RAM (${totalRamMb} MB): use LOW_END profile and keep render distance at 4–6 chunks.")
            }
            if (freeStorageGb < 2.0f) {
                add("Low free storage (${String.format("%.1f", freeStorageGb)} GB): leave at least 2 GB for runtime, assets, and worlds.")
            }
            if (gpuVendor.contains("Imagination", ignoreCase = true) || gpuRenderer.contains("PowerVR", ignoreCase = true)) {
                add("PowerVR GPU detected: GL4ES compatibility mode is usually more reliable than Vulkan/Zink.")
            }
            if (gpuRenderer.contains("SwiftShader", ignoreCase = true) || gpuRenderer.contains("llvmpipe", ignoreCase = true)) {
                add("Software renderer ($gpuRenderer) detected: hardware 3D performance will be limited.")
            }
            add("Compatibility varies by GPU driver, Android build, and mod list; zero lag cannot be guaranteed on all devices.")
        }

        return DeviceCompatibilityProfile(
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            androidRelease = Build.VERSION.RELEASE ?: "?",
            apiLevel = Build.VERSION.SDK_INT,
            primaryAbi = primaryAbi,
            supportedAbis = abis,
            is64Bit = is64Bit,
            totalRamMb = totalRamMb,
            availableRamMb = availRamMb,
            recommendedHeapMb = recommendedHeapMb,
            totalStorageGb = totalStorageGb,
            freeStorageGb = freeStorageGb,
            resolutionPx = resStr,
            refreshRateHz = hz,
            gpuVendor = gpuVendor,
            gpuRenderer = gpuRenderer,
            glEsVersionString = glVersionStr,
            glEsMajorMinor = glEsMajorMinor,
            recommendedRenderer = recommendedRenderer,
            recommendedProfile = recommendedProfile,
            compatibilityNotes = notes
        )
    }

    fun selectRecommendedRenderer(gpuVendor: String, gpuRenderer: String, glEsVersion: String): String {
        val v = gpuVendor.lowercase()
        val r = gpuRenderer.lowercase()
        val esFloat = glEsVersion.toFloatOrNull() ?: 2.0f
        return when {
            v.contains("qualcomm") || r.contains("adreno") -> if (esFloat >= 3.2f) "GL4ES" else "GL4ES"
            v.contains("arm") || r.contains("mali") -> if (esFloat >= 3.2f) "GL4ES" else "GL4ES"
            v.contains("samsung") || r.contains("xclipse") -> if (esFloat >= 3.2f) "ANGLE" else "GL4ES"
            v.contains("imagination") || r.contains("powervr") -> "GL4ES"
            else -> "GL4ES"
        }
    }

    private fun computeRecommendedHeapMb(totalRamMb: Long, is64Bit: Boolean): Int {
        if (!is64Bit) return 1024
        val pct = (totalRamMb * 0.42f).toInt()
        val snapped = (pct / 128) * 128
        return snapped.coerceIn(1024, 4096)
    }

    @Suppress("DEPRECATION")
    private fun readDisplayInfo(context: Context): Pair<String, Int> {
        return runCatching {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val display = wm.defaultDisplay
            val dm = context.resources.displayMetrics
            val res = "${dm.widthPixels}x${dm.heightPixels}"
            val hz = display?.refreshRate?.toInt()?.coerceAtLeast(30) ?: 60
            res to hz
        }.getOrDefault("Unknown" to 60)
    }

    private fun probeGpuInfo(fallbackGlEs: String): Triple<String, String, String> {
        cachedGpuInfo?.let { return it }
        val result = runCatching {
            val display: EGLDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (display == EGL14.EGL_NO_DISPLAY) {
                return@runCatching Triple("Unknown", "Unavailable", "OpenGL ES $fallbackGlEs")
            }
            val version = IntArray(2)
            if (!EGL14.eglInitialize(display, version, 0, version, 1)) {
                return@runCatching Triple("Unknown", "EGL init failed", "OpenGL ES $fallbackGlEs")
            }
            val configAttribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfigs, 0)
            val cfg = configs.firstOrNull()
                ?: run {
                    EGL14.eglTerminate(display)
                    return@runCatching Triple("Unknown", "No EGL config", "OpenGL ES $fallbackGlEs")
                }

            val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            val ctx: EGLContext = EGL14.eglCreateContext(display, cfg, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            val surfAttribs = intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE)
            val surf: EGLSurface = EGL14.eglCreatePbufferSurface(display, cfg, surfAttribs, 0)

            var vendor = "Unknown"
            var renderer = "Unknown"
            var glVer = "OpenGL ES $fallbackGlEs"
            if (ctx != EGL14.EGL_NO_CONTEXT && surf != EGL14.EGL_NO_SURFACE &&
                EGL14.eglMakeCurrent(display, surf, surf, ctx)
            ) {
                vendor = GLES20.glGetString(GLES20.GL_VENDOR)?.takeIf { it.isNotBlank() } ?: "Unknown"
                renderer = GLES20.glGetString(GLES20.GL_RENDERER)?.takeIf { it.isNotBlank() } ?: "Unknown"
                glVer = GLES20.glGetString(GLES20.GL_VERSION)?.takeIf { it.isNotBlank() } ?: glVer
                EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            }
            if (surf != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surf)
            if (ctx != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, ctx)
            EGL14.eglTerminate(display)
            Triple(vendor, renderer, glVer)
        }.getOrElse {
            Triple("Unknown", "Probe unavailable", "OpenGL ES $fallbackGlEs")
        }
        cachedGpuInfo = result
        return result
    }
}
