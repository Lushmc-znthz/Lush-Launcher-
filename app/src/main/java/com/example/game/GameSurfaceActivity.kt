package com.example.game

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.os.Bundle
import android.system.Os
import android.view.Gravity
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.example.domain.LaunchPipelineCoordinator
import com.example.domain.NativeBridgeLoader
import com.example.domain.RuntimeEngineManager
import com.example.domain.RuntimePackageInstaller
import com.oracle.dalvik.VMLauncher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.kdt.pojavlaunch.Logger
import net.kdt.pojavlaunch.utils.JREUtils
import java.io.File

/**
 * Real Android SurfaceView Game Launch Host for LUSH LAUNCHER.
 *
 * Uses the real bundled ARM64 native binaries:
 * - AngelAuraMC/Amethyst-Android v1.1.7 (libpojavexec.so, LGPL-3.0)
 * - AngelAuraMC/angelauramc-openjdk-build (OpenJDK 17 / 21 / 25 ARM64, GPLv2+CE)
 * - AngelAuraMC/HolyGL4ES (libng_gl4es.so, MIT) & MobileGlues
 * - AngelAuraMC/lwjgl3 (LWJGL 3.3.3 & 3.4.1 natives & JARs, BSD-3-Clause)
 * - AngelAuraMC/openal-soft (libopenal.so, LGPL-2.0+)
 * - AngelAuraMC/caciocavallo17 (headless AWT, GPLv2+CE)
 */
class GameSurfaceActivity : Activity(), SurfaceHolder.Callback {

    companion object {
        const val EXTRA_VERSION_ID = "extra_version_id"
        const val EXTRA_LOADER = "extra_loader"
        const val EXTRA_JAVA_MAJOR = "extra_java_major"
        const val EXTRA_RENDERER = "extra_renderer"
        const val EXTRA_RAM_MB = "extra_ram_mb"
        const val EXTRA_USERNAME = "extra_username"
        const val EXTRA_UUID = "extra_uuid"
        const val EXTRA_JVM_ARGS = "extra_jvm_args"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var surfaceView: SurfaceView
    private lateinit var logTextView: TextView
    private lateinit var statusHeader: TextView
    private lateinit var overlayView: LinearLayout
    private val logBuffer = StringBuilder()

    private var versionId: String = "1.21.4"
    private var loader: String = "VANILLA"
    private var javaMajor: Int = 21
    private var rendererKey: String = "GL4ES"
    private var ramMb: Int = 2048
    private var username: String = "Player"
    private var uuid: String = ""
    private var jvmArgs: String = ""
    private var launched = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        versionId = intent.getStringExtra(EXTRA_VERSION_ID) ?: "1.21.4"
        loader = intent.getStringExtra(EXTRA_LOADER) ?: "VANILLA"
        javaMajor = intent.getIntExtra(EXTRA_JAVA_MAJOR, 21)
        rendererKey = intent.getStringExtra(EXTRA_RENDERER) ?: "GL4ES"
        ramMb = intent.getIntExtra(EXTRA_RAM_MB, 2048)
        username = intent.getStringExtra(EXTRA_USERNAME) ?: "Player"
        uuid = intent.getStringExtra(EXTRA_UUID) ?: ""
        jvmArgs = intent.getStringExtra(EXTRA_JVM_ARGS) ?: ""

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#040918"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        surfaceView = SurfaceView(this).apply {
            holder.addCallback(this@GameSurfaceActivity)
        }
        root.addView(surfaceView)

        overlayView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 24, 36, 24)
            setBackgroundColor(Color.argb(215, 4, 9, 24))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        statusHeader = TextView(this).apply {
            text = "LUSH LAUNCHER • Preparing MC $versionId ($loader)…"
            setTextColor(Color.parseColor("#67E8F9"))
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        overlayView.addView(statusHeader)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply { topMargin = 12; bottomMargin = 12 }
        }
        logTextView = TextView(this).apply {
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 10.5f
            typeface = Typeface.MONOSPACE
        }
        scroll.addView(logTextView)
        overlayView.addView(scroll)

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }
        val toggleConsoleBtn = Button(this).apply {
            text = "Hide Log"
            setOnClickListener {
                overlayView.alpha = if (overlayView.alpha > 0.5f) 0.12f else 1f
            }
        }
        val copyBtn = Button(this).apply {
            text = "Copy Log"
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Lush Launch Log", logBuffer.toString()))
                Toast.makeText(this@GameSurfaceActivity, "Launch log copied.", Toast.LENGTH_SHORT).show()
            }
        }
        val closeBtn = Button(this).apply {
            text = "Exit"
            setOnClickListener { finish() }
        }
        btnRow.addView(toggleConsoleBtn)
        btnRow.addView(copyBtn)
        btnRow.addView(closeBtn)
        overlayView.addView(btnRow)

        root.addView(overlayView)
        setContentView(root)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        appendLog("[SURFACE] Android Surface created (${surfaceView.width}x${surfaceView.height}).")
        if (!launched) {
            launched = true
            scope.launch {
                runRealLaunchPipeline(holder)
            }
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        appendLog("[SURFACE] Resized to ${width}x${height} (format=$format).")
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        runCatching { JREUtils.releaseBridgeWindow() }
        appendLog("[SURFACE] Surface destroyed.")
    }

    private suspend fun runRealLaunchPipeline(holder: SurfaceHolder) = withContext(Dispatchers.IO) {
        // 1. Auto-extract bundled LWJGL 3.3.3 & 3.4.1 JARs, LWJGL 3.4.1 ARM64 natives, Caciocavallo 17, and Security XMLs
        appendLog("[ASSETS] Checking bundled LWJGL 3.3.3/3.4.1 & Caciocavallo 17 components…")
        RuntimePackageInstaller.ensureBundledComponentsExtracted(this@GameSurfaceActivity) { msg ->
            appendLog("[ASSETS] $msg")
        }

        // 2. Ensure javaMajor matches MC version (e.g. 26.x -> OpenJDK 25) and auto-extract bundled ARM64 JRE
        val detectedJava = NativeBridgeLoader.requiredJavaMajor(versionId)
        if (javaMajor < detectedJava) {
            appendLog("[JDK] Upgrading target JVM from Java $javaMajor to OpenJDK $detectedJava for MC $versionId.")
            javaMajor = detectedJava
        }
        val lwjglVer = NativeBridgeLoader.requiredLwjglVersion(versionId)

        if (!RuntimePackageInstaller.isJreInstalledAndVerified(this@GameSurfaceActivity, javaMajor)) {
            if (RuntimePackageInstaller.hasBundledJre(this@GameSurfaceActivity, javaMajor)) {
                updateHeader("Extracting OpenJDK $javaMajor ARM64 (first launch)…", "#67E8F9")
                val res = RuntimePackageInstaller.installBundledJre(this@GameSurfaceActivity, javaMajor) { msg ->
                    appendLog("[JDK$javaMajor] $msg")
                }
                appendLog("[JDK$javaMajor] ${res.message}")
                if (!res.success) {
                    updateHeader("OPENJDK $javaMajor EXTRACTION FAILED", "#F87171")
                    LaunchPipelineCoordinator.writeLog(this@GameSurfaceActivity, logBuffer.toString())
                    return@withContext
                }
            }
        }

        // 3. Configure environment variables via Os.setenv
        val env = NativeBridgeLoader.buildEnvironment(this@GameSurfaceActivity, versionId, javaMajor, rendererKey)
        env.envVars.forEach { (k, v) ->
            runCatching { Os.setenv(k, v, true) }
        }
        appendLog("[ENV] JAVA_HOME=${env.javaHome}")
        appendLog("[ENV] LD_LIBRARY_PATH=${env.ldLibraryPath}")
        appendLog("[ENV] Renderer=${env.rendererLibName} | LWJGL=${env.lwjglVersion}")

        // 4. Verify EGL14 context directly on this Android Surface
        appendLog("[EGL] ${testEglOnSurface(holder)}")

        // 5. Load real JNI native bridge & renderer libraries
        val jreLoaded = JREUtils.ensureLoaded()
        appendLog("[JNI] JREUtils.ensureLoaded() = $jreLoaded")
        val loads = NativeBridgeLoader.tryLoadAll(forceRefresh = true)
        loads.forEach { res ->
            appendLog("[JNI/${if (res.loaded) "OK" else res.status.name}] ${res.soname}: ${res.error ?: res.detail}")
        }

        val audit = RuntimeEngineManager.inspectRuntime(this@GameSurfaceActivity, javaMajor)
        val javaHome = File(env.javaHome)
        val libJvm = listOf(
            File(javaHome, "lib/server/libjvm.so"),
            File(javaHome, "lib/aarch64/server/libjvm.so")
        ).firstOrNull { it.exists() }
        val libJli = listOf(
            File(javaHome, "lib/jli/libjli.so"),
            File(javaHome, "lib/libjli.so"),
            File(javaHome, "lib/aarch64/jli/libjli.so")
        ).firstOrNull { it.exists() }

        if (!jreLoaded || libJvm == null) {
            appendLog("[BLOCKED] JRE/JNI bridge missing. jreLoaded=$jreLoaded libJvm=${libJvm?.absolutePath}")
            updateHeader("LAUNCH BLOCKED • MISSING NATIVE BRIDGE", "#FBBF24")
            LaunchPipelineCoordinator.writeLog(this@GameSurfaceActivity, logBuffer.toString())
            return@withContext
        }

        // 6. Initialize native bridge hooks, LD_LIBRARY_PATH, dlopen renderer & OpenJDK, attach Surface
        val mcRoot = File(filesDir, "minecraft")
        val gameDir = File(mcRoot, "instances/${versionId}_${loader.lowercase()}").apply { mkdirs() }
        val nativeLogFile = File(filesDir, "logs/native_jvm.log").apply { parentFile?.mkdirs() }

        runCatching {
            Logger.begin(nativeLogFile.absolutePath)
            Logger.addLogListener { line -> appendLog("[NATIVE] $line") }
        }
        runCatching { JREUtils.setLdLibraryPath(env.ldLibraryPath) }
        runCatching { JREUtils.setupExitMethod(this@GameSurfaceActivity) }
        runCatching { JREUtils.initializeHooks() }
        runCatching { JREUtils.chdir(gameDir.absolutePath) }

        val rendererPath = File(applicationInfo.nativeLibraryDir, env.rendererLibName).absolutePath
        val openalPath = File(applicationInfo.nativeLibraryDir, "libopenal.so").absolutePath
        appendLog("[DLOPEN] renderer ($rendererPath) = ${runCatching { JREUtils.dlopen(rendererPath) }.getOrDefault(false)}")
        appendLog("[DLOPEN] openal ($openalPath) = ${runCatching { JREUtils.dlopen(openalPath) }.getOrDefault(false)}")
        if (libJli != null) {
            appendLog("[DLOPEN] libjli (${libJli.absolutePath}) = ${runCatching { JREUtils.dlopen(libJli.absolutePath) }.getOrDefault(false)}")
        }
        appendLog("[DLOPEN] libjvm (${libJvm.absolutePath}) = ${runCatching { JREUtils.dlopen(libJvm.absolutePath) }.getOrDefault(false)}")

        runCatching { JREUtils.setupBridgeWindow(holder.surface) }
        appendLog("[BRIDGE] Android Surface attached to libpojavexec.so.")

        // 7. Build complete real classpath (bundled Android LWJGL 3.3.3 / 3.4.1 + Caciocavallo 17 + Mojang libs + client.jar)
        val cpEntries = mutableListOf<String>()
        val lwjglJarsDir = File(filesDir, "components/lwjgl3/$lwjglVer")
            .takeIf { it.exists() && it.listFiles().orEmpty().any { f -> f.extension == "jar" } }
            ?: File(filesDir, "components/lwjgl3/3.3.3")
        // Put Android-patched LWJGL & Caciocavallo 17 FIRST so desktop stubs never shadow them
        lwjglJarsDir.listFiles()
            ?.filter { it.extension == "jar" }
            ?.forEach { cpEntries += it.absolutePath }
        File(filesDir, "components/caciocavallo17").listFiles()
            ?.filter { it.extension == "jar" }
            ?.forEach { cpEntries += it.absolutePath }
        val clientJar = File(mcRoot, "versions/$versionId/$versionId.jar")
        if (clientJar.exists()) cpEntries += clientJar.absolutePath
        File(mcRoot, "libraries").walkTopDown()
            .filter {
                it.isFile && it.extension == "jar" &&
                    !it.absolutePath.contains("/org/lwjgl/") &&
                    !it.name.contains("natives-")
            }
            .forEach { cpEntries += it.absolutePath }

        val assetIndexId = runCatching {
            val jsonFile = File(mcRoot, "versions/$versionId/$versionId.json")
            if (jsonFile.exists()) {
                org.json.JSONObject(jsonFile.readText()).optJSONObject("assetIndex")?.optString("id")?.takeIf { it.isNotBlank() }
            } else null
        }.getOrNull() ?: versionId

        val mainClass = when (loader.uppercase()) {
            "FABRIC" -> "net.fabricmc.loader.impl.launch.knot.KnotClient"
            "QUILT" -> "org.quiltmc.loader.impl.launch.knot.KnotClient"
            "FORGE", "NEOFORGE" -> "cpw.mods.bootstraplauncher.BootstrapLauncher"
            else -> "net.minecraft.client.main.Main"
        }

        val lwjglNativePath = env.lwjglLibraryPath.ifBlank { applicationInfo.nativeLibraryDir }
        val combinedJavaLibPath = buildList {
            if (lwjglNativePath.isNotBlank()) add(lwjglNativePath)
            if (env.ldLibraryPath.isNotBlank()) add(env.ldLibraryPath)
        }.distinct().joinToString(":")

        val launchArgs = mutableListOf(
            "java",
            "-Xms${(ramMb / 2).coerceAtLeast(512)}M",
            "-Xmx${ramMb}M",
            "-Djava.home=${env.javaHome}",
            "-Djava.io.tmpdir=${cacheDir.absolutePath}",
            "-Duser.home=${mcRoot.absolutePath}",
            "-Djava.library.path=$combinedJavaLibPath",
            "-Dorg.lwjgl.librarypath=$lwjglNativePath",
            "-Dorg.lwjgl.opengl.libname=${env.rendererLibName}",
            "-Dorg.lwjgl.openal.libname=libopenal.so",
            "-Dminecraft.client.jar=${clientJar.absolutePath}",
            "-Dlog4j2.formatMsgNoLookups=true"
        )
        if (javaMajor >= 24) {
            launchArgs.add("--enable-native-access=ALL-UNNAMED")
        }
        jvmArgs.split(" ").filter { it.isNotBlank() }.forEach { launchArgs.add(it) }
        launchArgs.addAll(
            listOf(
                "-cp", cpEntries.joinToString(":"),
                mainClass,
                "--username", username,
                "--version", versionId,
                "--gameDir", gameDir.absolutePath,
                "--assetsDir", File(mcRoot, "assets").absolutePath,
                "--assetIndex", assetIndexId,
                "--uuid", uuid.ifBlank { "00000000-0000-0000-0000-000000000000" },
                "--accessToken", "0",
                "--userType", "legacy"
            )
        )

        updateHeader("Starting OpenJDK $javaMajor JVM • MC $versionId (LWJGL $lwjglVer)…", "#34D399")
        appendLog("[EXEC] LWJGL JARs=${lwjglJarsDir.absolutePath} | natives=$lwjglNativePath")
        appendLog("[EXEC] Launching VMLauncher.launchJVM(${launchArgs.size} args, ${cpEntries.size} classpath JARs)…")
        LaunchPipelineCoordinator.writeLog(this@GameSurfaceActivity, logBuffer.toString())

        try {
            val exitCode = VMLauncher.launchJVM(launchArgs.toTypedArray())
            appendLog("[EXIT] OpenJDK $javaMajor JVM exited with code $exitCode.")
            LaunchPipelineCoordinator.writeLog(this@GameSurfaceActivity, logBuffer.toString())
            updateHeader("JVM EXITED (code $exitCode)", if (exitCode == 0) "#34D399" else "#FBBF24")
        } catch (t: Throwable) {
            appendLog("[JVM ERROR] ${t.javaClass.simpleName}: ${t.localizedMessage}")
            LaunchPipelineCoordinator.writeLog(this@GameSurfaceActivity, logBuffer.toString())
            updateHeader("JVM LAUNCH ERROR • ${t.javaClass.simpleName}", "#F87171")
        }
    }

    private fun testEglOnSurface(holder: SurfaceHolder): String {
        return runCatching {
            val display: EGLDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (display == EGL14.EGL_NO_DISPLAY) return@runCatching "EGL_NO_DISPLAY"
            val ver = IntArray(2)
            if (!EGL14.eglInitialize(display, ver, 0, ver, 1)) return@runCatching "eglInitialize failed"
            val cfgAttr = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numCfg = IntArray(1)
            EGL14.eglChooseConfig(display, cfgAttr, 0, configs, 0, 1, numCfg, 0)
            val cfg = configs.firstOrNull() ?: return@runCatching "No EGL config"
            val ctx: EGLContext = EGL14.eglCreateContext(
                display, cfg, EGL14.EGL_NO_CONTEXT,
                intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0
            )
            val surf: EGLSurface = EGL14.eglCreateWindowSurface(display, cfg, holder.surface, intArrayOf(EGL14.EGL_NONE), 0)
            var info = "Surface EGL failed"
            if (ctx != EGL14.EGL_NO_CONTEXT && surf != EGL14.EGL_NO_SURFACE &&
                EGL14.eglMakeCurrent(display, surf, surf, ctx)
            ) {
                val vendor = GLES20.glGetString(GLES20.GL_VENDOR) ?: "?"
                val renderer = GLES20.glGetString(GLES20.GL_RENDERER) ?: "?"
                val glVer = GLES20.glGetString(GLES20.GL_VERSION) ?: "?"
                info = "OK • EGL ${ver[0]}.${ver[1]} • $vendor / $renderer ($glVer)"
                EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            }
            if (surf != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surf)
            if (ctx != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, ctx)
            EGL14.eglTerminate(display)
            info
        }.getOrElse { "EGL error: ${it.localizedMessage}" }
    }

    private fun updateHeader(text: String, hex: String) {
        runOnUiThread {
            if (::statusHeader.isInitialized) {
                statusHeader.text = text
                statusHeader.setTextColor(Color.parseColor(hex))
            }
        }
    }

    private fun appendLog(line: String) {
        synchronized(logBuffer) {
            logBuffer.append(line).append('\n')
        }
        runOnUiThread {
            if (::logTextView.isInitialized) {
                logTextView.text = logBuffer.toString()
            }
        }
    }

    override fun onDestroy() {
        runCatching { JREUtils.releaseBridgeWindow() }
        scope.cancel()
        super.onDestroy()
    }
}
